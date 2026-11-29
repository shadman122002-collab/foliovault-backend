import { readFileSync, existsSync } from "node:fs";
import { resolve } from "node:path";
import { Files } from "files-sdk";
import { neon } from "files-sdk/neon";

function loadDotEnvIfPresent(filePath) {
  if (!existsSync(filePath)) return;
  const content = readFileSync(filePath, "utf8");
  for (const rawLine of content.split(/\r?\n/)) {
    const line = rawLine.trim();
    if (!line || line.startsWith("#")) continue;
    const eqIdx = line.indexOf("=");
    if (eqIdx <= 0) continue;
    const key = line.slice(0, eqIdx).trim();
    let val = line.slice(eqIdx + 1).trim();
    if (
      (val.startsWith('"') && val.endsWith('"')) ||
      (val.startsWith("'") && val.endsWith("'"))
    ) {
      val = val.slice(1, -1);
    }
    if (!process.env[key]) {
      process.env[key] = val;
    }
  }
}

// Load .env.local / .env without ever printing secret values
loadDotEnvIfPresent(resolve(process.cwd(), ".env.local"));
loadDotEnvIfPresent(resolve(process.cwd(), ".env"));
loadDotEnvIfPresent(resolve(process.cwd(), "backend/.env.local"));
loadDotEnvIfPresent(resolve(process.cwd(), "backend/.env"));

const missing = ["AWS_ACCESS_KEY_ID", "AWS_SECRET_ACCESS_KEY", "AWS_ENDPOINT_URL_S3"].filter(
  (name) => !process.env[name],
);
if (missing.length > 0) {
  console.error(
    `Missing required Neon Object Storage environment variables: ${missing.join(", ")}. ` +
      "Run `neon deploy` and `neon env pull` first.",
  );
  process.exit(1);
}

const bucket = process.env.NEON_STORAGE_BUCKET || "uploads";
const testKey = "foliovault-storage-test.txt";
const expectedContent = `FolioVault Neon Object Storage check (${new Date().toISOString()})\nPrivate bucket: ${bucket}\n`;

const files = new Files({ adapter: neon({ bucket }) });

console.log(`1. Uploading harmless test file "${testKey}" to private bucket "${bucket}"...`);
await files.upload(testKey, expectedContent, { contentType: "text/plain; charset=utf-8" });

console.log(`2. Listing objects in "${bucket}"...`);
const listed = await files.list({ prefix: testKey });
const items = Array.isArray(listed) ? listed : listed?.items ?? listed?.objects ?? [];
const found = items.some((entry) => (typeof entry === "string" ? entry : entry?.key) === testKey);
if (!found) {
  console.error(`Expected "${testKey}" in bucket listing, but did not find it.`);
  process.exit(1);
}
console.log(`   Confirmed "${testKey}" exists in bucket "${bucket}".`);

console.log(`3. Reading "${testKey}" back...`);
const downloaded = await files.download(testKey);
const retrievedText = await downloaded.text();
console.log("   Retrieved test file contents:");
console.log("--- BEGIN TEST FILE ---");
process.stdout.write(retrievedText);
if (!retrievedText.endsWith("\n")) console.log();
console.log("--- END TEST FILE ---");

if (retrievedText !== expectedContent) {
  console.error("Retrieved contents did not match uploaded test content.");
  process.exit(1);
}

console.log("SUCCESS: Neon Object Storage upload, list, and read verification passed.");
