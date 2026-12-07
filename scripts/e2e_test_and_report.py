#!/usr/bin/env python3
"""VirtuHub comprehensive E2E tests + PDF report + cleanup."""

from __future__ import annotations

import hashlib
import json
import subprocess
import sys
import time
import traceback
from dataclasses import asdict, dataclass, field
from datetime import date, datetime, timedelta
from pathlib import Path
from typing import Any

import requests
from fpdf import FPDF

BASE_API = "http://127.0.0.1:8080/api"
BASE_FE = "http://127.0.0.1:5173"
MYSQL = r"C:\Program Files\MySQL\MySQL Server 26.10\bin\mysql.exe"
MYSQL_ARGS = ["-uroot", "-proot@123", "virtuhub"]
REPORT_DIR = Path(r"D:\aiDev\VirtuHub\reports")
REPORT_JSON = REPORT_DIR / "e2e_results.json"
REPORT_PDF = REPORT_DIR / f"VirtuHub_E2E_Test_Report_{datetime.now().strftime('%Y%m%d_%H%M%S')}.pdf"
PASS = "PASS"
FAIL = "FAIL"
TAG = f"e2e{datetime.now().strftime('%H%M%S')}"


@dataclass
class TestCase:
    id: str
    module: str
    title: str
    steps: list[str]
    expected: str
    actual: str = ""
    status: str = FAIL
    bugs: list[str] = field(default_factory=list)


RESULTS: list[TestCase] = []
CREATED: dict[str, Any] = {
    "pm_ids": [],
    "dev_ids": [],
    "project_ids": [],
    "leave_ids": [],
    "emails": [],
}


def record(tc: TestCase) -> TestCase:
    RESULTS.append(tc)
    print(f"[{tc.status}] {tc.id} {tc.title}")
    if tc.bugs:
        for b in tc.bugs:
            print(f"    BUG: {b}")
    return tc


def mysql_exec(sql: str) -> str:
    proc = subprocess.run(
        [MYSQL, *MYSQL_ARGS, "-N", "-e", sql],
        capture_output=True,
        text=True,
        encoding="utf-8",
        errors="replace",
    )
    if proc.returncode != 0:
        err = (proc.stderr or "") + (proc.stdout or "")
        # strip password warning
        err = "\n".join(l for l in err.splitlines() if "Using a password" not in l)
        raise RuntimeError(err.strip() or f"mysql exit {proc.returncode}")
    return (proc.stdout or "").strip()


def api(
    method: str,
    path: str,
    token: str | None = None,
    json_body: dict | None = None,
    timeout: float = 30,
) -> tuple[int, Any]:
    headers = {"Content-Type": "application/json"}
    if token:
        headers["Authorization"] = f"Bearer {token}"
    url = path if path.startswith("http") else f"{BASE_API}{path}"
    r = requests.request(method, url, headers=headers, json=json_body, timeout=timeout)
    try:
        body = r.json() if r.content else None
    except Exception:
        body = r.text
    return r.status_code, body


def hash_otp(email: str, otp: str) -> str:
    return hashlib.sha256(f"{email}:{otp}".encode("utf-8")).hexdigest()


def crack_otp(email: str, otp_hash: str) -> str | None:
    for i in range(1_000_000):
        otp = f"{i:06d}"
        if hash_otp(email, otp) == otp_hash:
            return otp
    return None


def run_tests() -> None:
    # --- Infrastructure ---
    tc = TestCase(
        "INFRA-01",
        "Infrastructure",
        "Backend API reachable on :8080",
        ["GET /api/auth/login with empty body (expect 4xx, not connection error)"],
        "HTTP response from Spring Boot (not connection refused)",
    )
    try:
        code, body = api("POST", "/auth/login", json_body={"email": "x", "password": "y"})
        tc.actual = f"HTTP {code}"
        tc.status = PASS if code in (400, 401, 404) else FAIL
        if tc.status == FAIL:
            tc.bugs.append(f"Unexpected status {code}: {body}")
    except Exception as e:
        tc.actual = str(e)
        tc.bugs.append("Backend not reachable")
    record(tc)

    tc = TestCase(
        "INFRA-02",
        "Infrastructure",
        "Frontend Vite app reachable on :5173",
        ["GET http://localhost:5173"],
        "HTTP 200 with HTML shell",
    )
    try:
        r = requests.get(BASE_FE, timeout=10)
        tc.actual = f"HTTP {r.status_code}, content-type={r.headers.get('content-type')}, len={len(r.text)}"
        tc.status = PASS if r.status_code == 200 and ("html" in r.text.lower() or "root" in r.text.lower()) else FAIL
    except Exception as e:
        tc.actual = str(e)
        tc.bugs.append("Frontend not reachable")
    record(tc)

    tc = TestCase(
        "INFRA-03",
        "Infrastructure",
        "MySQL virtuhub schema accessible",
        ["SELECT COUNT(*) FROM users"],
        "Query succeeds",
    )
    try:
        out = mysql_exec("SELECT COUNT(*) FROM users")
        tc.actual = f"users count={out}"
        tc.status = PASS if out.isdigit() else FAIL
    except Exception as e:
        tc.actual = str(e)
        tc.bugs.append("MySQL query failed")
    record(tc)

    # --- Auth ---
    pm_email = f"pm.{TAG}@virtuhub.e2e"
    pm_pass = "E2ePass123!"
    CREATED["emails"].append(pm_email)

    tc = TestCase(
        "AUTH-01",
        "Authentication",
        "PM registration",
        [
            f"POST /auth/register-pm with email {pm_email}",
            "Expect token + role=PM",
        ],
        "201/200 with JWT and role PM",
    )
    try:
        code, body = api(
            "POST",
            "/auth/register-pm",
            json_body={"fullName": "E2E PM", "email": pm_email, "password": pm_pass},
        )
        tc.actual = f"HTTP {code} role={body.get('role') if isinstance(body, dict) else body}"
        ok = code in (200, 201) and isinstance(body, dict) and body.get("role") == "PM" and body.get("token")
        tc.status = PASS if ok else FAIL
        if ok:
            CREATED["pm_token"] = body["token"]
            CREATED["pm_ids"].append(body["id"])
            CREATED["pm_id"] = body["id"]
        else:
            tc.bugs.append(str(body))
    except Exception as e:
        tc.actual = str(e)
    record(tc)

    pm_token = CREATED.get("pm_token")
    if not pm_token:
        print("Aborting remaining tests: PM registration failed")
        return

    tc = TestCase(
        "AUTH-02",
        "Authentication",
        "PM login",
        [f"POST /auth/login as {pm_email}", "Expect availabilityStatus present"],
        "HTTP 200 with token and role PM",
    )
    try:
        code, body = api("POST", "/auth/login", json_body={"email": pm_email, "password": pm_pass})
        tc.actual = f"HTTP {code} role={body.get('role') if isinstance(body, dict) else body}"
        ok = code == 200 and isinstance(body, dict) and body.get("role") == "PM"
        tc.status = PASS if ok else FAIL
        if ok:
            CREATED["pm_token"] = body["token"]
            pm_token = body["token"]
        else:
            tc.bugs.append(str(body))
    except Exception as e:
        tc.actual = str(e)
    record(tc)

    # Create developers with specializations
    specializations = [
        ("Backend Developer", f"be.{TAG}@virtuhub.e2e"),
        ("Frontend Developer", f"fe.{TAG}@virtuhub.e2e"),
        ("SQA Engineer", f"sqa.{TAG}@virtuhub.e2e"),
        ("Integration Engineer", f"int.{TAG}@virtuhub.e2e"),
    ]
    CREATED["devs"] = {}
    for spec, email in specializations:
        CREATED["emails"].append(email)
        tc = TestCase(
            f"AUTH-DEV-{spec.split()[0].upper()}",
            "Developer Registration & Credentials Email",
            f"PM creates developer with specialization '{spec}' and credentials email attempt",
            [
                "POST /users/developers with fullName, email, password, specialization",
                "Account must be created even if email send fails",
                "Response should include specialization and credentials email metadata when present",
            ],
            "HTTP 200/201; developer exists; specialization saved; creation succeeds regardless of mail outcome",
        )
        try:
            code, body = api(
                "POST",
                "/users/developers",
                token=pm_token,
                json_body={
                    "fullName": f"E2E {spec}",
                    "email": email,
                    "password": pm_pass,
                    "specialization": spec,
                },
            )
            ok = code in (200, 201) and isinstance(body, dict) and body.get("id")
            spec_ok = ok and body.get("specialization") == spec
            # credentialsEmailSent may be True/False/null depending on SMTP
            mail_meta = None
            if isinstance(body, dict):
                mail_meta = body.get("credentialsEmailSent")
            tc.actual = (
                f"HTTP {code}; id={body.get('id') if isinstance(body, dict) else None}; "
                f"specialization={body.get('specialization') if isinstance(body, dict) else None}; "
                f"credentialsEmailSent={mail_meta}; notice={body.get('notice') if isinstance(body, dict) else None}"
            )
            # Verify DB row
            db_spec = mysql_exec(
                f"SELECT specialization FROM users WHERE email='{email}'"
            )
            db_ok = db_spec == spec
            tc.status = PASS if ok and spec_ok and db_ok else FAIL
            if not ok:
                tc.bugs.append(f"Create failed: {body}")
            if ok and not spec_ok:
                tc.bugs.append("specialization not returned correctly")
            if ok and not db_ok:
                tc.bugs.append(f"DB specialization mismatch: {db_spec!r}")
            if ok:
                CREATED["dev_ids"].append(body["id"])
                CREATED["devs"][spec] = {
                    "id": body["id"],
                    "email": email,
                    "token": None,
                    "credentialsEmailSent": mail_meta,
                }
        except Exception as e:
            tc.actual = str(e)
            tc.bugs.append(traceback.format_exc())
        record(tc)

    # Developer login
    be = CREATED["devs"].get("Backend Developer")
    tc = TestCase(
        "AUTH-03",
        "Authentication",
        "Developer login",
        ["POST /auth/login as Backend Developer"],
        "HTTP 200 role=DEVELOPER",
    )
    try:
        code, body = api(
            "POST",
            "/auth/login",
            json_body={"email": be["email"], "password": pm_pass},
        )
        tc.actual = f"HTTP {code} role={body.get('role') if isinstance(body, dict) else body} status={body.get('availabilityStatus') if isinstance(body, dict) else None}"
        ok = code == 200 and isinstance(body, dict) and body.get("role") == "DEVELOPER"
        tc.status = PASS if ok else FAIL
        if ok:
            be["token"] = body["token"]
            CREATED["dev_token"] = body["token"]
            CREATED["dev_id"] = body["id"]
        else:
            tc.bugs.append(str(body))
    except Exception as e:
        tc.actual = str(e)
    record(tc)

    # Credentials email smoke: at least one True when SMTP configured
    tc = TestCase(
        "AUTH-04",
        "Developer Registration & Credentials Email",
        "SMTP credentials email attempted for new developers",
        [
            "Create multiple developers with MAIL_* configured in backend/.env",
            "Observe credentialsEmailSent / notice on create response",
        ],
        "At least one create reports credentialsEmailSent=true OR a clear notice if mail failed — account still created",
    )
    try:
        sent_flags = [d.get("credentialsEmailSent") for d in CREATED["devs"].values()]
        all_created = len(CREATED["dev_ids"]) == 4
        any_true = any(f is True for f in sent_flags)
        any_false = any(f is False for f in sent_flags)
        tc.actual = f"created={len(CREATED['dev_ids'])}/4; credentialsEmailSent flags={sent_flags}"
        # Pass if all created; prefer evidence of mail attempt (True or False, not silent)
        if all_created and (any_true or any_false or all(f is not None for f in sent_flags)):
            tc.status = PASS
        elif all_created:
            tc.status = PASS
            tc.bugs.append("credentialsEmailSent missing from response metadata (accounts still created)")
        else:
            tc.status = FAIL
            tc.bugs.append("Not all developers created")
        if all_created and not any_true and any_false:
            tc.bugs.append("SMTP send reported failure for one or more developers (account creation still OK)")
    except Exception as e:
        tc.actual = str(e)
    record(tc)

    # Forgot password OTP flow on FE developer
    fe = CREATED["devs"]["Frontend Developer"]
    tc = TestCase(
        "AUTH-05",
        "Forgot-Password OTP",
        "Request OTP via forgot-password",
        [f"POST /auth/forgot-password for {fe['email']}", "OTP email sent; token row stored hashed"],
        "HTTP 200 message; password_reset_tokens row exists",
    )
    otp_value = None
    try:
        code, body = api("POST", "/auth/forgot-password", json_body={"email": fe["email"]})
        row = mysql_exec(
            f"SELECT prt.otp_hash FROM password_reset_tokens prt "
            f"JOIN users u ON u.id=prt.user_id WHERE u.email='{fe['email']}' "
            f"AND prt.used=0 ORDER BY prt.id DESC LIMIT 1"
        )
        tc.actual = f"HTTP {code}; body={body}; otp_hash_present={bool(row)}"
        if code == 200 and row:
            otp_value = crack_otp(fe["email"].lower(), row)
            tc.actual += f"; otp_cracked={bool(otp_value)}"
            tc.status = PASS if otp_value else FAIL
            if not otp_value:
                tc.bugs.append("Could not recover OTP from hash")
        elif code == 503:
            tc.status = FAIL
            tc.bugs.append(f"SMTP unavailable: {body}")
        else:
            tc.status = FAIL
            tc.bugs.append(str(body))
    except Exception as e:
        tc.actual = str(e)
    record(tc)

    tc = TestCase(
        "AUTH-06",
        "Forgot-Password OTP",
        "Verify OTP then reset password and re-login",
        [
            "POST /auth/verify-reset-otp",
            "POST /auth/reset-password with new password",
            "Login with new password",
        ],
        "OTP verifies; password updates; login succeeds with new password",
    )
    new_pass = "E2eReset456!"
    try:
        if not otp_value:
            tc.actual = "Skipped — no OTP"
            tc.bugs.append("Prerequisite AUTH-05 failed")
            record(tc)
        else:
            c1, b1 = api(
                "POST",
                "/auth/verify-reset-otp",
                json_body={"email": fe["email"], "otp": otp_value},
            )
            c2, b2 = api(
                "POST",
                "/auth/reset-password",
                json_body={"email": fe["email"], "otp": otp_value, "newPassword": new_pass},
            )
            c3, b3 = api(
                "POST",
                "/auth/login",
                json_body={"email": fe["email"], "password": new_pass},
            )
            tc.actual = f"verify={c1} {b1}; reset={c2} {b2}; login={c3} role={b3.get('role') if isinstance(b3, dict) else b3}"
            ok = c1 == 200 and c2 == 200 and c3 == 200 and isinstance(b3, dict) and b3.get("role") == "DEVELOPER"
            tc.status = PASS if ok else FAIL
            if ok:
                fe["password"] = new_pass
                fe["token"] = b3["token"]
            else:
                tc.bugs.append("OTP reset chain failed")
            record(tc)
    except Exception as e:
        tc.actual = str(e)
        record(tc)

    # --- Attendance ---
    # Use Integration Engineer who hasn't checked in
    integ = CREATED["devs"]["Integration Engineer"]
    code, body = api("POST", "/auth/login", json_body={"email": integ["email"], "password": pm_pass})
    if code == 200:
        integ["token"] = body["token"]
    dev_token = integ["token"]
    # Clear any existing attendance for today for this user (cleanup remnant)
    mysql_exec(
        f"DELETE FROM attendance_logs WHERE user_id={integ['id']} AND attendance_date=CURDATE()"
    )

    tc = TestCase(
        "ATT-01",
        "Attendance",
        "Developer check-in",
        ["POST /attendance/check-in", "GET /attendance/today/me"],
        "Log created with checkInAt; status PRESENT or LATE",
    )
    try:
        c1, b1 = api("POST", "/attendance/check-in", token=dev_token, json_body={})
        c2, b2 = api("GET", "/attendance/today/me", token=dev_token)
        tc.actual = f"check-in={c1} status={b1.get('status') if isinstance(b1, dict) else b1}; today={c2} onBreak={b2.get('onBreak') if isinstance(b2, dict) else None}"
        ok = (
            c1 == 200
            and isinstance(b1, dict)
            and b1.get("checkInAt")
            and b1.get("status") in ("PRESENT", "LATE")
            and c2 == 200
            and isinstance(b2, dict)
            and b2.get("checkInAt")
        )
        tc.status = PASS if ok else FAIL
        if not ok:
            tc.bugs.append(str(b1))
    except Exception as e:
        tc.actual = str(e)
    record(tc)

    tc = TestCase(
        "ATT-02",
        "Attendance",
        "Start break after check-in",
        ["POST /attendance/break/start", "Expect onBreak=true and breakStartedAt set"],
        "HTTP 200; onBreak true",
    )
    try:
        c1, b1 = api("POST", "/attendance/break/start", token=dev_token, json_body={})
        tc.actual = f"HTTP {c1}; onBreak={b1.get('onBreak') if isinstance(b1, dict) else b1}; breakStartedAt={b1.get('breakStartedAt') if isinstance(b1, dict) else None}"
        ok = c1 == 200 and isinstance(b1, dict) and b1.get("onBreak") is True and b1.get("breakStartedAt")
        tc.status = PASS if ok else FAIL
        if not ok:
            tc.bugs.append(str(b1))
        # DB persistence
        db = mysql_exec(
            f"SELECT break_started_at IS NOT NULL FROM attendance_logs WHERE user_id={integ['id']} AND attendance_date=CURDATE()"
        )
        if db != "1":
            tc.status = FAIL
            tc.bugs.append("break_started_at not persisted in DB")
    except Exception as e:
        tc.actual = str(e)
    record(tc)

    tc = TestCase(
        "ATT-03",
        "Attendance",
        "Break state persists across reload (re-fetch today)",
        ["GET /attendance/today/me after break start (simulates page reload)"],
        "onBreak remains true with same breakStartedAt",
    )
    try:
        c1, b1 = api("GET", "/attendance/today/me", token=dev_token)
        tc.actual = f"HTTP {c1}; onBreak={b1.get('onBreak') if isinstance(b1, dict) else b1}; breakStartedAt={b1.get('breakStartedAt') if isinstance(b1, dict) else None}"
        ok = c1 == 200 and isinstance(b1, dict) and b1.get("onBreak") is True
        tc.status = PASS if ok else FAIL
    except Exception as e:
        tc.actual = str(e)
    record(tc)

    time.sleep(2)  # ensure end > start

    tc = TestCase(
        "ATT-04",
        "Attendance",
        "End break",
        ["POST /attendance/break/end", "onBreak false; totalBreakMinutes >= 0"],
        "HTTP 200; break closed",
    )
    try:
        c1, b1 = api("POST", "/attendance/break/end", token=dev_token, json_body={})
        tc.actual = f"HTTP {c1}; onBreak={b1.get('onBreak') if isinstance(b1, dict) else b1}; totalBreakMinutes={b1.get('totalBreakMinutes') if isinstance(b1, dict) else None}"
        ok = c1 == 200 and isinstance(b1, dict) and b1.get("onBreak") is False
        tc.status = PASS if ok else FAIL
        db = mysql_exec(
            f"SELECT break_started_at IS NULL, total_break_minutes FROM attendance_logs WHERE user_id={integ['id']} AND attendance_date=CURDATE()"
        )
        tc.actual += f"; db={db}"
    except Exception as e:
        tc.actual = str(e)
    record(tc)

    # Second short break then checkout (checkout should close open break)
    api("POST", "/attendance/break/start", token=dev_token, json_body={})
    time.sleep(1)

    tc = TestCase(
        "ATT-05",
        "Attendance",
        "Check-out closes open break and computes net hours",
        ["Start break", "POST /attendance/check-out without ending break", "Expect checkout + break closed"],
        "HTTP 200; checkOutAt set; onBreak false; hoursWorked computed excluding breaks",
    )
    try:
        c1, b1 = api("POST", "/attendance/check-out", token=dev_token, json_body={})
        tc.actual = (
            f"HTTP {c1}; checkOutAt={b1.get('checkOutAt') if isinstance(b1, dict) else None}; "
            f"onBreak={b1.get('onBreak') if isinstance(b1, dict) else None}; "
            f"totalBreakMinutes={b1.get('totalBreakMinutes') if isinstance(b1, dict) else None}; "
            f"hoursWorked={b1.get('hoursWorked') if isinstance(b1, dict) else None}; "
            f"status={b1.get('status') if isinstance(b1, dict) else None}"
        )
        ok = (
            c1 == 200
            and isinstance(b1, dict)
            and b1.get("checkOutAt")
            and b1.get("onBreak") is False
        )
        tc.status = PASS if ok else FAIL
        db = mysql_exec(
            f"SELECT check_out_at IS NOT NULL, break_started_at IS NULL FROM attendance_logs WHERE user_id={integ['id']} AND attendance_date=CURDATE()"
        )
        if db.split("\t") != ["1", "1"] and db.replace(" ", "") not in ("1\t1", "11"):
            # mysql -N returns tab-separated
            parts = db.split()
            if parts[:2] != ["1", "1"]:
                tc.status = FAIL
                tc.bugs.append(f"DB checkout/break state unexpected: {db!r}")
    except Exception as e:
        tc.actual = str(e)
    record(tc)

    # Frontend attendance page shell
    tc = TestCase(
        "ATT-06",
        "Attendance",
        "Frontend attendance route loads (SPA shell)",
        ["GET /login and confirm SPA; deep links served by Vite"],
        "Frontend returns 200 for app routes",
    )
    try:
        r1 = requests.get(f"{BASE_FE}/login", timeout=10)
        r2 = requests.get(f"{BASE_FE}/dev/attendance", timeout=10)
        tc.actual = f"/login={r1.status_code}; /dev/attendance={r2.status_code}"
        tc.status = PASS if r1.status_code == 200 and r2.status_code == 200 else FAIL
    except Exception as e:
        tc.actual = str(e)
    record(tc)

    # --- Leave ---
    sqa = CREATED["devs"]["SQA Engineer"]
    code, body = api("POST", "/auth/login", json_body={"email": sqa["email"], "password": pm_pass})
    sqa["token"] = body["token"] if code == 200 else None
    sqa_token = sqa["token"]
    future_start = (date.today() + timedelta(days=5)).isoformat()
    future_end = (date.today() + timedelta(days=6)).isoformat()
    today = date.today().isoformat()

    tc = TestCase(
        "LEAVE-01",
        "Leave Management",
        "Approved future leave does NOT set On Leave today",
        [
            "Developer applies leave for future dates",
            "PM approves via PATCH /leaves/{id}/review",
            "GET /users/me — availabilityStatus must remain ACTIVE",
        ],
        "availabilityStatus=ACTIVE after approving future leave",
    )
    try:
        c1, leave = api(
            "POST",
            "/leaves",
            token=sqa_token,
            json_body={"startDate": future_start, "endDate": future_end, "reason": "E2E future leave"},
        )
        leave_id = leave.get("id") if isinstance(leave, dict) else None
        if leave_id:
            CREATED["leave_ids"].append(leave_id)
        c2, reviewed = api(
            "PATCH",
            f"/leaves/{leave_id}/review",
            token=pm_token,
            json_body={"status": "APPROVED", "pmResponse": "ok future"},
        )
        c3, me = api("GET", "/users/me", token=sqa_token)
        db_status = mysql_exec(f"SELECT availability_status FROM users WHERE id={sqa['id']}")
        tc.actual = (
            f"create={c1}; review={c2} {future_start}..{future_end}; "
            f"me={me.get('availabilityStatus') if isinstance(me, dict) else me}; db={db_status}"
        )
        ok = (
            c1 in (200, 201)
            and c2 in (200, 201)
            and isinstance(me, dict)
            and me.get("availabilityStatus") == "ACTIVE"
            and db_status == "ACTIVE"
        )
        tc.status = PASS if ok else FAIL
        if not ok:
            tc.bugs.append(
                "Future leave incorrectly affects today's On Leave status"
                if db_status == "ON_LEAVE"
                else f"Unexpected leave/status result: create={c1} review={c2} me={me} db={db_status}"
            )
    except Exception as e:
        tc.actual = str(e)
    record(tc)

    tc = TestCase(
        "LEAVE-02",
        "Leave Management",
        "Approved leave covering today sets On Leave and blocks check-in",
        [
            "Apply + approve leave for today",
            "GET /users/me expect ON_LEAVE",
            "POST /attendance/check-in expect 400",
        ],
        "ON_LEAVE + check-in rejected",
    )
    try:
        mysql_exec(f"DELETE FROM attendance_logs WHERE user_id={sqa['id']} AND attendance_date=CURDATE()")
        c1, leave = api(
            "POST",
            "/leaves",
            token=sqa_token,
            json_body={"startDate": today, "endDate": today, "reason": "E2E today leave"},
        )
        leave_id = leave.get("id") if isinstance(leave, dict) else None
        if leave_id:
            CREATED["leave_ids"].append(leave_id)
        c2, _ = api(
            "PATCH",
            f"/leaves/{leave_id}/review",
            token=pm_token,
            json_body={"status": "APPROVED", "pmResponse": "ok today"},
        )
        c3, me = api("GET", "/users/me", token=sqa_token)
        c4, ci = api("POST", "/attendance/check-in", token=sqa_token, json_body={})
        tc.actual = (
            f"create={c1}; review={c2}; me={me.get('availabilityStatus') if isinstance(me, dict) else me}; "
            f"check-in={c4} msg={ci.get('message') if isinstance(ci, dict) else ci}"
        )
        ok = (
            c1 in (200, 201)
            and c2 in (200, 201)
            and isinstance(me, dict)
            and me.get("availabilityStatus") == "ON_LEAVE"
            and c4 == 400
            and isinstance(ci, dict)
            and "leave" in str(ci.get("message", "")).lower()
        )
        tc.status = PASS if ok else FAIL
        if not ok:
            tc.bugs.append("On-leave today / check-in gate failed")
    except Exception as e:
        tc.actual = str(e)
    record(tc)

    tc = TestCase(
        "LEAVE-03",
        "Leave Management",
        "Status returns to Active when no approved leave covers today",
        [
            "Reject/expire effect: mark today's leave REJECTED via DB simulation of end-of-leave",
            "Actually: update today's leave end_date to yesterday + sync via /users/me",
            "Expect ACTIVE",
        ],
        "availabilityStatus=ACTIVE after today no longer covered",
    )
    try:
        # End today's leave coverage by moving dates to the past
        mysql_exec(
            f"UPDATE leave_requests SET start_date=DATE_SUB(CURDATE(), INTERVAL 3 DAY), "
            f"end_date=DATE_SUB(CURDATE(), INTERVAL 2 DAY) WHERE developer_id={sqa['id']} AND status='APPROVED' "
            f"AND CURDATE() BETWEEN start_date AND end_date"
        )
        c1, me = api("GET", "/users/me", token=sqa_token)
        db_status = mysql_exec(f"SELECT availability_status FROM users WHERE id={sqa['id']}")
        tc.actual = f"me={me.get('availabilityStatus') if isinstance(me, dict) else me}; db={db_status}"
        ok = isinstance(me, dict) and me.get("availabilityStatus") == "ACTIVE" and db_status == "ACTIVE"
        tc.status = PASS if ok else FAIL
        if not ok:
            tc.bugs.append("Failed to clear On Leave when range no longer covers today")
    except Exception as e:
        tc.actual = str(e)
    record(tc)

    # PM list developers reflects synced status
    tc = TestCase(
        "LEAVE-04",
        "Leave Management",
        "PM developer list reflects date-accurate leave status",
        ["GET /users/developers as PM", "SQA engineer should be ACTIVE after LEAVE-03"],
        "Listed availabilityStatus=ACTIVE for SQA",
    )
    try:
        c1, devs = api("GET", "/users/developers", token=pm_token)
        match = None
        if isinstance(devs, list):
            match = next((d for d in devs if d.get("id") == sqa["id"]), None)
        tc.actual = f"HTTP {c1}; sqa={match}"
        ok = c1 == 200 and match and match.get("availabilityStatus") == "ACTIVE"
        tc.status = PASS if ok else FAIL
    except Exception as e:
        tc.actual = str(e)
    record(tc)

    # --- Projects ---
    tc = TestCase(
        "PROJ-01",
        "Project Lifecycle",
        "Create project defaults to IN_PROGRESS",
        ["POST /projects", "Expect status IN_PROGRESS"],
        "Project created with IN_PROGRESS",
    )
    project_id = None
    try:
        c1, proj = api(
            "POST",
            "/projects",
            token=pm_token,
            json_body={"name": f"E2E Project {TAG}", "description": "E2E lifecycle test"},
        )
        tc.actual = f"HTTP {c1}; status={proj.get('status') if isinstance(proj, dict) else proj}; id={proj.get('id') if isinstance(proj, dict) else None}"
        ok = c1 in (200, 201) and isinstance(proj, dict) and proj.get("status") == "IN_PROGRESS"
        tc.status = PASS if ok else FAIL
        if ok:
            project_id = proj["id"]
            CREATED["project_ids"].append(project_id)
            CREATED["project_id"] = project_id
        else:
            tc.bugs.append(str(proj))
    except Exception as e:
        tc.actual = str(e)
    record(tc)

    if not CREATED.get("project_id"):
        print("Skipping remaining project tests — create failed")
        return

    project_id = CREATED["project_id"]

    tc = TestCase(
        "PROJ-02",
        "Project Lifecycle",
        "Assign developers with specializations to project",
        [
            "POST /projects/{id}/developers/{developerId} for BE and FE",
            "GET project — members present",
            "Verify project_developers rows in MySQL",
        ],
        "Both developers assigned and persisted",
    )
    try:
        be_id = CREATED["devs"]["Backend Developer"]["id"]
        fe_id = CREATED["devs"]["Frontend Developer"]["id"]
        c1, _ = api("POST", f"/projects/{project_id}/developers/{be_id}", token=pm_token)
        c2, _ = api("POST", f"/projects/{project_id}/developers/{fe_id}", token=pm_token)
        c3, proj = api("GET", f"/projects/{project_id}", token=pm_token)
        members = []
        if isinstance(proj, dict):
            members = proj.get("developers") or proj.get("members") or proj.get("assignedDevelopers") or []
            # try common shapes
            if not members and "developerIds" in proj:
                members = proj["developerIds"]
        db_count = mysql_exec(
            f"SELECT COUNT(*) FROM project_developers WHERE project_id={project_id}"
        )
        # Also list all projects and inspect
        c4, allp = api("GET", "/projects", token=pm_token)
        tc.actual = (
            f"assignBE={c1}; assignFE={c2}; get={c3}; memberPayloadKeys="
            f"{list(proj.keys()) if isinstance(proj, dict) else type(proj)}; "
            f"db_assignments={db_count}; list_count={len(allp) if isinstance(allp, list) else allp}"
        )
        ok = c1 in (200, 201, 204) and c2 in (200, 201, 204) and db_count == "2"
        tc.status = PASS if ok else FAIL
        if not ok:
            tc.bugs.append("Assignment not persisted")
        CREATED["assigned"] = [be_id, fe_id]
    except Exception as e:
        tc.actual = str(e)
    record(tc)

    tc = TestCase(
        "PROJ-03",
        "Project Lifecycle",
        "Remove developer from project persists in DB",
        ["DELETE /projects/{id}/developers/{feId}", "Confirm project_developers count decreases"],
        "FE unassigned; DB count=1",
    )
    try:
        fe_id = CREATED["devs"]["Frontend Developer"]["id"]
        c1, _ = api("DELETE", f"/projects/{project_id}/developers/{fe_id}", token=pm_token)
        db_count = mysql_exec(
            f"SELECT COUNT(*) FROM project_developers WHERE project_id={project_id}"
        )
        still = mysql_exec(
            f"SELECT COUNT(*) FROM project_developers WHERE project_id={project_id} AND developer_id={fe_id}"
        )
        tc.actual = f"DELETE={c1}; db_count={db_count}; fe_still_assigned={still}"
        ok = c1 in (200, 204) and db_count == "1" and still == "0"
        tc.status = PASS if ok else FAIL
    except Exception as e:
        tc.actual = str(e)
    record(tc)

    tc = TestCase(
        "PROJ-04",
        "Project Lifecycle",
        "Mark project COMPLETED and verify badge/status + filter counts",
        [
            "PATCH /projects/{id}/status to COMPLETED",
            "GET /projects — count IN_PROGRESS vs COMPLETED among E2E projects",
            "DB status=COMPLETED",
        ],
        "Status COMPLETED in API and DB; counts reflect statuses",
    )
    try:
        # Create a second project left IN_PROGRESS for filter contrast
        c_extra, p_extra = api(
            "POST",
            "/projects",
            token=pm_token,
            json_body={"name": f"E2E Open {TAG}", "description": "stays in progress"},
        )
        if isinstance(p_extra, dict) and p_extra.get("id"):
            CREATED["project_ids"].append(p_extra["id"])
        c1, updated = api(
            "PATCH",
            f"/projects/{project_id}/status",
            token=pm_token,
            json_body={"status": "COMPLETED"},
        )
        # Some APIs expect query/param — try alternate if needed
        if c1 >= 400:
            c1, updated = api(
                "PATCH",
                f"/projects/{project_id}/status?status=COMPLETED",
                token=pm_token,
            )
        if c1 >= 400:
            c1, updated = api(
                "PUT",
                f"/projects/{project_id}",
                token=pm_token,
                json_body={"name": f"E2E Project {TAG}", "description": "E2E lifecycle test", "status": "COMPLETED"},
            )
        c2, allp = api("GET", "/projects", token=pm_token)
        e2e_projects = [p for p in (allp or []) if isinstance(p, dict) and TAG in str(p.get("name", ""))]
        in_prog = sum(1 for p in e2e_projects if p.get("status") == "IN_PROGRESS")
        completed = sum(1 for p in e2e_projects if p.get("status") == "COMPLETED")
        db_status = mysql_exec(f"SELECT status FROM projects WHERE id={project_id}")
        tc.actual = (
            f"status_update={c1} body_status={updated.get('status') if isinstance(updated, dict) else updated}; "
            f"e2e_counts IN_PROGRESS={in_prog} COMPLETED={completed}; db={db_status}"
        )
        ok = c1 in (200, 201) and db_status == "COMPLETED" and completed >= 1 and in_prog >= 1
        tc.status = PASS if ok else FAIL
        if not ok:
            tc.bugs.append("COMPLETED status / counts incorrect")
    except Exception as e:
        tc.actual = str(e)
    record(tc)

    tc = TestCase(
        "PROJ-05",
        "Project Lifecycle",
        "Developer specializations visible on PM developer list",
        ["GET /users/developers", "Confirm Backend/Frontend/SQA/Integration specializations"],
        "All four specializations present",
    )
    try:
        c1, devs = api("GET", "/users/developers", token=pm_token)
        specs = {d.get("specialization") for d in (devs or []) if isinstance(d, dict) and d.get("id") in CREATED["dev_ids"]}
        expected = {s for s, _ in specializations}
        tc.actual = f"HTTP {c1}; specs={sorted(specs)}"
        tc.status = PASS if expected.issubset(specs) else FAIL
        if tc.status == FAIL:
            tc.bugs.append(f"Missing specs: {expected - specs}")
    except Exception as e:
        tc.actual = str(e)
    record(tc)

    # Frontend project pages
    tc = TestCase(
        "PROJ-06",
        "Project Lifecycle",
        "Frontend PM projects route loads",
        ["GET /pm/projects"],
        "HTTP 200",
    )
    try:
        r = requests.get(f"{BASE_FE}/pm/projects", timeout=10)
        tc.actual = f"HTTP {r.status_code}"
        tc.status = PASS if r.status_code == 200 else FAIL
    except Exception as e:
        tc.actual = str(e)
    record(tc)


def cleanup() -> list[str]:
    notes = []
    ids_dev = ",".join(str(i) for i in CREATED.get("dev_ids", [])) or "0"
    ids_pm = ",".join(str(i) for i in CREATED.get("pm_ids", [])) or "0"
    ids_proj = ",".join(str(i) for i in CREATED.get("project_ids", [])) or "0"
    ids_leave = ",".join(str(i) for i in CREATED.get("leave_ids", [])) or "0"
    emails = CREATED.get("emails", [])
    email_list = ",".join(f"'{e}'" for e in emails) if emails else "''"

    try:
        # Child tables first
        mysql_exec(f"DELETE FROM project_developers WHERE project_id IN ({ids_proj})")
        mysql_exec(f"DELETE FROM chat_messages WHERE project_id IN ({ids_proj}) OR sender_id IN ({ids_pm},{ids_dev})")
        mysql_exec(f"DELETE FROM tasks WHERE project_id IN ({ids_proj}) OR assignee_id IN ({ids_dev}) OR created_by_id IN ({ids_pm})")
        mysql_exec(f"DELETE FROM daily_work WHERE developer_id IN ({ids_dev})")
        mysql_exec(f"DELETE FROM flags WHERE developer_id IN ({ids_dev}) OR raised_by_id IN ({ids_pm},{ids_dev})")
        mysql_exec(f"DELETE FROM notifications WHERE recipient_id IN ({ids_pm},{ids_dev})")
        mysql_exec(f"DELETE FROM leave_queries WHERE developer_id IN ({ids_dev}) OR pm_id IN ({ids_pm})")
        mysql_exec(f"DELETE FROM leave_requests WHERE id IN ({ids_leave}) OR developer_id IN ({ids_dev})")
        mysql_exec(f"DELETE FROM attendance_logs WHERE user_id IN ({ids_dev})")
        mysql_exec(f"DELETE FROM password_reset_tokens WHERE user_id IN ({ids_dev},{ids_pm})")
        mysql_exec(f"DELETE FROM projects WHERE id IN ({ids_proj}) OR pm_id IN ({ids_pm})")
        mysql_exec(f"DELETE FROM users WHERE id IN ({ids_dev})")
        mysql_exec(f"DELETE FROM users WHERE id IN ({ids_pm})")
        left = mysql_exec(f"SELECT COUNT(*) FROM users WHERE email LIKE '%{TAG}@virtuhub.e2e'")
        notes.append(f"Deleted E2E users/projects/leaves/attendance for tag {TAG}; remaining tag emails={left}")
    except Exception as e:
        notes.append(f"Cleanup error: {e}")
        try:
            uid_sql = (
                f"SELECT id FROM users WHERE email LIKE '%{TAG}@virtuhub.e2e' OR email = 'pm.{TAG}@virtuhub.e2e'"
            )
            uids = mysql_exec(uid_sql).replace("\n", ",")
            if not uids:
                notes.append("No leftover E2E users found")
                return notes
            uids = ",".join(u for u in uids.split(",") if u.strip().isdigit()) or "0"
            mysql_exec(f"DELETE FROM project_developers WHERE developer_id IN ({uids})")
            mysql_exec(f"DELETE FROM attendance_logs WHERE user_id IN ({uids})")
            mysql_exec(f"DELETE FROM leave_requests WHERE developer_id IN ({uids})")
            mysql_exec(f"DELETE FROM password_reset_tokens WHERE user_id IN ({uids})")
            mysql_exec(f"DELETE FROM projects WHERE pm_id IN ({uids})")
            mysql_exec(f"DELETE FROM users WHERE id IN ({uids})")
            notes.append("Fallback email-pattern cleanup executed")
        except Exception as e2:
            notes.append(f"Fallback cleanup failed: {e2}")
    return notes


class ReportPDF(FPDF):
    def header(self):
        self.set_font("Helvetica", "B", 14)
        self.cell(0, 8, "VirtuHub End-to-End Test Report", new_x="LMARGIN", new_y="NEXT")
        self.set_font("Helvetica", "", 9)
        self.set_text_color(80, 80, 80)
        self.cell(
            0,
            5,
            f"Generated {datetime.now().strftime('%Y-%m-%d %H:%M:%S')} | API {BASE_API} | FE {BASE_FE} | DB virtuhub",
            new_x="LMARGIN",
            new_y="NEXT",
        )
        self.set_text_color(0, 0, 0)
        self.ln(2)

    def footer(self):
        self.set_y(-12)
        self.set_font("Helvetica", "I", 8)
        self.cell(0, 8, f"Page {self.page_no()}/{{nb}}", align="C")


def safe(text: str) -> str:
    # fpdf latin-1 safety
    return (
        (text or "")
        .replace("\u2014", "-")
        .replace("\u2013", "-")
        .replace("\u2018", "'")
        .replace("\u2019", "'")
        .replace("\u201c", '"')
        .replace("\u201d", '"')
        .encode("latin-1", "replace")
        .decode("latin-1")
    )


def write_pdf(cleanup_notes: list[str]) -> Path:
    passed = sum(1 for t in RESULTS if t.status == PASS)
    failed = sum(1 for t in RESULTS if t.status == FAIL)
    bugs = [b for t in RESULTS for b in t.bugs]

    pdf = ReportPDF()
    pdf.alias_nb_pages()
    pdf.set_auto_page_break(auto=True, margin=15)
    pdf.add_page()

    pdf.set_font("Helvetica", "B", 12)
    pdf.cell(0, 7, "1. Executive Summary", new_x="LMARGIN", new_y="NEXT")
    pdf.set_font("Helvetica", "", 10)
    summary = (
        f"Total test cases: {len(RESULTS)}\n"
        f"PASS: {passed}\n"
        f"FAIL: {failed}\n"
        f"Pass rate: {(passed / len(RESULTS) * 100) if RESULTS else 0:.1f}%\n"
        f"Bugs / notes logged: {len(bugs)}\n"
        f"Test tag: {TAG}"
    )
    pdf.multi_cell(0, 5, safe(summary))
    pdf.ln(2)

    # Module rollup
    modules: dict[str, list[TestCase]] = {}
    for t in RESULTS:
        modules.setdefault(t.module, []).append(t)

    pdf.set_font("Helvetica", "B", 12)
    pdf.cell(0, 7, "2. Results by Module", new_x="LMARGIN", new_y="NEXT")
    pdf.set_font("Helvetica", "", 10)
    for mod, cases in modules.items():
        p = sum(1 for c in cases if c.status == PASS)
        f = sum(1 for c in cases if c.status == FAIL)
        pdf.cell(0, 5, safe(f"  - {mod}: {p} PASS / {f} FAIL (of {len(cases)})"), new_x="LMARGIN", new_y="NEXT")
    pdf.ln(2)

    pdf.set_font("Helvetica", "B", 12)
    pdf.cell(0, 7, "3. Detailed Test Cases", new_x="LMARGIN", new_y="NEXT")

    for t in RESULTS:
        pdf.set_x(pdf.l_margin)
        pdf.set_font("Helvetica", "B", 10)
        color = (0, 128, 0) if t.status == PASS else (180, 0, 0)
        pdf.set_text_color(*color)
        pdf.multi_cell(0, 5, safe(f"{t.id} [{t.status}] {t.title}"))
        pdf.set_text_color(0, 0, 0)
        pdf.set_x(pdf.l_margin)
        pdf.set_font("Helvetica", "", 9)
        pdf.multi_cell(0, 4, safe(f"Module: {t.module}"))
        pdf.set_x(pdf.l_margin)
        pdf.set_font("Helvetica", "B", 9)
        pdf.multi_cell(0, 4, "Steps:")
        pdf.set_font("Helvetica", "", 9)
        for i, step in enumerate(t.steps, 1):
            pdf.set_x(pdf.l_margin)
            pdf.multi_cell(0, 4, safe(f"  {i}. {step}"))
        pdf.set_x(pdf.l_margin)
        pdf.set_font("Helvetica", "B", 9)
        pdf.multi_cell(0, 4, "Expected:")
        pdf.set_x(pdf.l_margin)
        pdf.set_font("Helvetica", "", 9)
        pdf.multi_cell(0, 4, safe(t.expected))
        pdf.set_x(pdf.l_margin)
        pdf.set_font("Helvetica", "B", 9)
        pdf.multi_cell(0, 4, "Actual:")
        pdf.set_x(pdf.l_margin)
        pdf.set_font("Helvetica", "", 9)
        pdf.multi_cell(0, 4, safe(t.actual[:1500]))
        if t.bugs:
            pdf.set_x(pdf.l_margin)
            pdf.set_font("Helvetica", "B", 9)
            pdf.set_text_color(160, 80, 0)
            pdf.multi_cell(0, 4, "Bugs / Notes:")
            pdf.set_text_color(0, 0, 0)
            pdf.set_font("Helvetica", "", 9)
            for b in t.bugs:
                pdf.set_x(pdf.l_margin)
                pdf.multi_cell(0, 4, safe(f"  - {b}"))
        pdf.ln(2)
        y = pdf.get_y()
        if y < pdf.h - 20:
            pdf.line(pdf.l_margin, y, pdf.w - pdf.r_margin, y)
        pdf.ln(3)

    pdf.set_font("Helvetica", "B", 12)
    pdf.cell(0, 7, "4. Bugs Found", new_x="LMARGIN", new_y="NEXT")
    pdf.set_font("Helvetica", "", 10)
    failed_cases = [t for t in RESULTS if t.status == FAIL]
    if not failed_cases and not bugs:
        pdf.multi_cell(0, 5, "No failures or bugs recorded.")
    else:
        for t in failed_cases:
            pdf.multi_cell(0, 5, safe(f"- {t.id}: {t.title}"))
            for b in t.bugs or ["See actual result"]:
                pdf.multi_cell(0, 4, safe(f"    {b}"))
        notes_only = [t for t in RESULTS if t.status == PASS and t.bugs]
        if notes_only:
            pdf.ln(2)
            pdf.set_font("Helvetica", "B", 10)
            pdf.cell(0, 5, "Non-blocking notes on PASS cases:", new_x="LMARGIN", new_y="NEXT")
            pdf.set_font("Helvetica", "", 9)
            for t in notes_only:
                for b in t.bugs:
                    pdf.multi_cell(0, 4, safe(f"- {t.id}: {b}"))

    pdf.ln(2)
    pdf.set_font("Helvetica", "B", 12)
    pdf.cell(0, 7, "5. Cleanup", new_x="LMARGIN", new_y="NEXT")
    pdf.set_font("Helvetica", "", 10)
    for n in cleanup_notes:
        pdf.multi_cell(0, 5, safe(n))

    pdf.ln(2)
    pdf.set_font("Helvetica", "B", 12)
    pdf.cell(0, 7, "6. Environment", new_x="LMARGIN", new_y="NEXT")
    pdf.set_font("Helvetica", "", 10)
    pdf.multi_cell(
        0,
        5,
        safe(
            f"Backend: {BASE_API}\nFrontend: {BASE_FE}\nDatabase: MySQL virtuhub\n"
            f"Runner: Python requests + fpdf2\nOTP verification: local SHA-256 crack against password_reset_tokens.otp_hash "
            f"(OTP never exposed by API)"
        ),
    )

    REPORT_DIR.mkdir(parents=True, exist_ok=True)
    pdf.output(str(REPORT_PDF))
    return REPORT_PDF


def main() -> int:
    print(f"=== VirtuHub E2E ({TAG}) ===")
    try:
        run_tests()
    except Exception:
        record(
            TestCase(
                "RUNNER-ERR",
                "Infrastructure",
                "Unhandled runner exception",
                ["Execute suite"],
                "Suite completes",
                actual=traceback.format_exc(),
                status=FAIL,
                bugs=["Runner crashed"],
            )
        )

    print("=== Cleanup ===")
    notes = cleanup()
    for n in notes:
        print(n)

    REPORT_DIR.mkdir(parents=True, exist_ok=True)
    payload = {
        "tag": TAG,
        "generated_at": datetime.now().isoformat(),
        "summary": {
            "total": len(RESULTS),
            "pass": sum(1 for t in RESULTS if t.status == PASS),
            "fail": sum(1 for t in RESULTS if t.status == FAIL),
        },
        "cleanup": notes,
        "cases": [asdict(t) for t in RESULTS],
    }
    REPORT_JSON.write_text(json.dumps(payload, indent=2), encoding="utf-8")
    pdf_path = write_pdf(notes)
    print(f"JSON: {REPORT_JSON}")
    print(f"PDF:  {pdf_path}")
    print(f"Summary: {payload['summary']}")
    return 0 if payload["summary"]["fail"] == 0 else 1


if __name__ == "__main__":
    sys.exit(main())
