# Rules for the coding agent
- Do only the task given. Do not touch files outside its scope.
- Never commit or push. Leave changes in the working tree.
- Never edit tests to make them pass, unless the task says so.
- There is no local Android build here. Never claim tests pass; CI on GitHub is the verifier.
- BubbleStateTest "an old timer does not hide a newer line" already fails on main. Ignore it.
- When done, run git diff --stat and report exactly which files changed and why.
- If unsure, stop and ask instead of guessing.
