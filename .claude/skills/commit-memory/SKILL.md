---
name: commit-message
description: Compose a clear git commit message for a finished task. Use ONLY when the user explicitly says the task is complete and asks for a commit message.
disable-model-invocation: true
---

# Commit message for a finished task

Goal: a short, clear commit message that anyone reading the git history understands without seeing the chat.

This skill only writes the message text. It does not commit and does not
touch any other file (including progress.txt, README.md, AGENTS.md).

## Steps

1. Read only. Run `git status` and `git diff` (staged and unstaged) to see the
   changes that are NOT committed yet. Do NOT read the commit history.
   Do NOT run `git add`, `git commit` or `git push`.
2. Base the message ONLY on the final diff. Ignore earlier drafts, reverted
   attempts and anything the user changed by hand afterwards.
3. Write the message in exactly this format:

```
<Subject: imperative, max 70 chars>

What:
- <what was added or changed, WHERE (class / file / endpoint / template), and WHY>

Task №: <number>
- Task: <one line: what the task was>
```

Example:

```
Add CSV and JSON export of applications on the kanban board

What:
- Added ExportService and GET /applications/export?format=csv|json in
  JobApplicationController, so users can download all board applications
- Added "Export" buttons to board.html so export is reachable from the board
- CSV uses UTF-8 with BOM and ";" separator so it opens correctly in Excel and Sheets

Task №: 3.2
- Task: export applications from the board to CSV (Excel/Sheets) and JSON
```

4. Show the message in a code block and wait. The user will commit it themselves.

## Rules

- Language: English, unless the user asks for another language.
- Subject: imperative mood ("Add", "Fix", "Refactor"), no period at the end.
- "What" describes the result, not a detailed change log: one bullet per
  logical change, each saying what, where and why. Aim for 2-5 bullets.
- Name real files, classes and endpoints so the reader can find them.
- Task number: take it from the user's message or the branch name. If it is not
  clear, ask. Never invent it.
- The "Task" line is a short description of the goal, in the user's words if given.
- Facts only. Describe only what is actually in the diff. Do not claim tests
  pass or that anything works unless it was verified in this session.
- Never include secrets, tokens, passwords or personal data.
- One commit = one logical change. If the diff mixes unrelated changes, say so
  and suggest splitting it into separate commits.
