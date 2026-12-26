# Northstar design system

Read `README.md` first: the idea, what is in each file, and how a screen is put together. Then `design/PICKS.md`. On the owner's Mac there are
also `PROGRESS.md` (where the work stands) and `design/FEEDBACK.md` (what they have said about how a UI should feel).
**This repo is public:** both are git-ignored and stay so, and nothing private goes in a file or a commit message.

- **Check:** `./check.sh` before every commit. Never silence a warning or an accessibility rule: fix what it found.
- **Picks:** a look the user picked changes only when they pick again (the `pick-design` skill). Don't decide a look alone.
- **Public names** start with `Northstar`, and the package is `com.muthukumar.northstar.design`.
- **Everything comes from the theme:** `Northstar.colors`, `type`, `space`, `motion`. No raw colours, no new curves.
- **What goes here:** every piece you see and touch. What a task means, whole screens, the widget and the Insights chart stay in
  the Northstar app (`../northstar`).
- **Every new part or state** also goes in the demo app, which is what the accessibility test covers.
- **A changed public name** breaks the Northstar app: change it there too, and build it with `design.local=true`.
- **Other systems:** Weave and Tint are separate. Don't copy their look.
