#!/usr/bin/env python3
"""Create the admin account, or set a new password on it. Run on the server itself:

    ./dev.sh create-admin

The email must already be in GUMMI_ADMIN_EMAILS (infrastructure/admin.env). The password is typed
here, sent straight to the auth service on this machine, and never shown, logged or stored in plain text.
"""
import getpass
import json
import os
import sys
import urllib.error
import urllib.request

AUTH_URL = os.environ.get("GUMMI_AUTH_URL", "http://localhost:6081")


def main():
    listed = [e for e in os.environ.get("GUMMI_ADMIN_EMAILS", "").split(",") if e and not e.endswith("@example.test")]
    default = listed[0] if listed else ""
    email = input(f"Admin email{f' [{default}]' if default else ''}: ").strip() or default
    name = input("Your name, as Gummi shows it: ").strip()
    password = getpass.getpass("New password (12 characters or more): ")
    if password != getpass.getpass("Same password again: "):
        sys.exit("The passwords don't match. Nothing was changed.")
    if len(password) < 12:
        sys.exit("Admin passwords need at least 12 characters. Nothing was changed.")

    body = json.dumps({"email": email, "fullName": name, "password": password}).encode()
    request = urllib.request.Request(f"{AUTH_URL}/internal/admin/setup", data=body, method="POST",
                                     headers={"Content-Type": "application/json"})
    try:
        with urllib.request.urlopen(request, timeout=20) as response:
            person = json.loads(response.read())
    except urllib.error.HTTPError as error:
        message = json.loads(error.read() or b"{}").get("message", error.reason)
        if "GUMMI_ADMIN_EMAILS" in message:
            message += " (If you just edited infrastructure/admin.env, restart with ./dev.sh restart.)"
        sys.exit(f"Not changed: {message}")
    except urllib.error.URLError:
        sys.exit(f"Couldn't reach the auth service at {AUTH_URL}. Is it running?")
    print(f"Done. {person['fullName']} can now log in with {email} and open the admin dashboard.")


if __name__ == "__main__":
    main()
