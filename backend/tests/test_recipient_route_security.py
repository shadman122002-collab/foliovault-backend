from fastapi.routing import APIRoute

from app.main import app
from app.security import require_authorized_device_with_pop


def test_all_recipient_pdf_and_chat_routes_require_device_proof_of_possession():
    protected_prefixes = (
        "/api/v1/documents/",
        "/api/v1/chat/",
    )
    protected_routes = [
        route
        for route in app.routes
        if isinstance(route, APIRoute) and route.path.startswith(protected_prefixes)
    ]

    assert protected_routes, "Expected protected document and chat routes to be registered"

    for route in protected_routes:
        dependency_calls = {dependency.call for dependency in route.dependant.dependencies}
        assert require_authorized_device_with_pop in dependency_calls, (
            f"{sorted(route.methods or [])} {route.path} must require a registered device "
            "proof-of-possession dependency, which also checks the global key ban"
        )



def test_all_owner_api_routes_require_an_owner_session():
    from app.security import require_owner_session

    owner_routes = [
        route
        for route in app.routes
        if isinstance(route, APIRoute) and route.path.startswith("/api/v1/owner/")
    ]
    assert owner_routes, "Expected Owner API routes to be registered"

    public_owner_routes = {"/api/v1/owner/auth/login"}
    for route in owner_routes:
        if route.path in public_owner_routes:
            continue
        dependency_calls = {dependency.call for dependency in route.dependant.dependencies}
        assert require_owner_session in dependency_calls, (
            f"{sorted(route.methods or [])} {route.path} must require an Owner session"
        )


def test_activation_and_token_exchange_enforce_global_ban_checks():
    import inspect
    from app.main import activate_device, create_auth_challenge, exchange_signed_challenge_for_token

    # Activation and token exchange grant/refresh document access and must check
    # the global registered-key ban. A challenge alone grants no access; it is
    # also used for device-bound notification-token refresh after access expiry.
    for endpoint in (activate_device, exchange_signed_challenge_for_token):
        unwrapped_endpoint = inspect.unwrap(endpoint)
        assert "ensure_device_not_banned" in unwrapped_endpoint.__code__.co_names, (
            f"{endpoint.__name__} must check the global registered-key ban"
        )

    challenge_source = inspect.getsource(inspect.unwrap(create_auth_challenge))
    assert "challenge alone grants no document access" in challenge_source
