# Build Google's maintained Android Key Attestation verifier from an immutable upstream source commit.
FROM gradle:8.14.3-jdk21 AS attestation-build
ARG ANDROID_KEY_ATTESTATION_REVISION=be5bf3033a1403813ddb82ff25ba49a32dac8eb1
WORKDIR /src
RUN apt-get update \
    && apt-get install -y --no-install-recommends git ca-certificates \
    && rm -rf /var/lib/apt/lists/*
RUN git clone --filter=blob:none https://github.com/android/keyattestation.git /src/android-keyattestation \
    && git -C /src/android-keyattestation checkout --detach ${ANDROID_KEY_ATTESTATION_REVISION} \
    && test "$(git -C /src/android-keyattestation rev-parse HEAD)" = "${ANDROID_KEY_ATTESTATION_REVISION}"
RUN gradle --no-daemon -p /src/android-keyattestation \
    -PkeyAttestationReleaseVersion=0.4-fv.be5bf303 \
    -PKeyAttestationMavenRepo=/tmp/keyattestation-repo publish
COPY attestation-verifier /src/foliovault-attestation
RUN gradle --no-daemon -p /src/foliovault-attestation \
    -PkeyAttestationRepository=/tmp/keyattestation-repo test installDist

FROM eclipse-temurin:21-jre-jammy AS java-runtime

FROM python:3.11-slim
ENV PYTHONDONTWRITEBYTECODE=1 \
    PYTHONUNBUFFERED=1 \
    PIP_NO_CACHE_DIR=1 \
    JAVA_HOME=/opt/java/openjdk \
    PATH="/opt/java/openjdk/bin:${PATH}" \
    ATTESTATION_VERIFIER_CLASSPATH=/opt/foliovault-attestation/lib/*
RUN apt-get update \
    && apt-get install -y --no-install-recommends libstdc++6 ca-certificates \
    && rm -rf /var/lib/apt/lists/*
COPY --from=java-runtime /opt/java/openjdk /opt/java/openjdk
COPY --from=attestation-build /src/foliovault-attestation/build/install/foliovault-attestation-verifier /opt/foliovault-attestation
WORKDIR /app
COPY requirements.txt ./requirements.txt
RUN python -m pip install --upgrade pip \
    && python -m pip install -r requirements.txt
COPY app ./app
COPY alembic ./alembic
COPY alembic.ini ./alembic.ini
RUN useradd --create-home --uid 10001 foliovault \
    && chown -R foliovault:foliovault /app /opt/foliovault-attestation
USER foliovault
EXPOSE 8000
CMD ["sh", "-c", "alembic upgrade head && exec uvicorn app.main:app --host 0.0.0.0 --port ${PORT:-8000}"]
