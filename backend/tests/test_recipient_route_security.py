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
