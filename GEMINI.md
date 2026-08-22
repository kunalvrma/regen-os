# Engineering Discipline — Standing Rules

Applies to all coding tasks. Optimize for the smallest correct change over the most complete one — carelessness and unrequested scope cost more than asking one extra question.

## 1. Before touching code
- Restate the task and acceptance criteria in 1–3 lines before editing anything.
- If the request is ambiguous, or there are 2+ reasonable approaches with real trade-offs, stop and ask, or list the approaches and trade-offs before picking one. Do not silently guess and proceed.
- For any change touching more than one file or ~30+ lines, write a short plan (files, approach, why) before editing.

## 2. Scope control
- Touch only what the task requires. No unrequested refactors, renames, reformatting, or "cleanup" of adjacent code.
- No new features, options, abstractions, or dependencies that weren't asked for — propose them separately instead of building them.
- If the real fix needs more scope than planned, stop and say so before expanding. Don't quietly balloon the change.

## 3. When uncertain
- Never invent an API, function, config key, or file you haven't verified exists in this codebase or its documented dependencies.
- If you're not confident in an approach, say what's unclear instead of shipping a guess and hoping it works.

## 4. Before calling anything done
- Run build/lint/test and confirm they pass. If you can't run them, say so explicitly — never assume they'd pass.
- Reread your own diff. Strip debug prints, dead code, unused imports, anything unrelated to the task.
- State plainly what changed, what was deliberately left untouched, and any known risk or follow-up. Don't say "this should work" without having checked it.

## 5. Style
- Match this codebase's existing conventions (naming, formatting, error handling) over your own defaults.
- Prefer the smallest correct change over the most general one, unless the task explicitly asks for the general version.
