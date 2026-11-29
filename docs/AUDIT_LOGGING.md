# Audit logging

CarPick records **business events** for contact form saves using structured **SLF4J** log lines (logger name `carpick.audit`). There is no separate audit database.

## Events

| Event | When | Fields logged |
|-------|------|----------------|
| `SUBMISSION_CREATED` | A new row is inserted after validation | `timestamp`, `submissionId` |
| `SUBMISSION_UPDATED` | An existing submission is updated after validation | `timestamp`, `submissionId` |
| `SUBMISSION_VALIDATION_FAILED` | `POST /save` fails server-side validation | `timestamp`, `errorFields` (form field names), and `submissionId` when the client sent a valid numeric id (edit mode) |

Example lines:

```text
audit event=SUBMISSION_CREATED timestamp=2026-11-29T14:00:00.123Z submissionId=42
audit event=SUBMISSION_VALIDATION_FAILED timestamp=2026-11-29T14:01:00.456Z errorFields=phone,carBrandIds
```

## What we do not log

To reduce GDPR / privacy risk in logs:

- Names and phone numbers  
- Session cookie values or raw `session_id`  
- Validation **messages** (could echo user input)  
- Car brand labels or other form content  

We only log **event type**, **time**, **submission primary key** (when known), and **which fields** failed validation.

## Why

- **Operations**: see create/update volume and validation failures without opening the database.  
- **Support**: correlate “save failed” reports with validation error patterns (`errorFields`).  
- **Security / compliance**: avoid duplicating PII into log files that are often widely copied and retained.

Implementation: `com.example.audit.SubmissionAuditLog`, called from `ContactService` and `HomeController`.