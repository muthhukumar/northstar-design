# Northstar design system: the picks

What the user has chosen. (It was called Weave 2.0 until 26 Dec 2026, and the pages in `lab/` still say so.) Change a pick only when the user picks again. New rounds use the `pick-design`
skill; the lab below holds rounds 1 to 7.
The page to pick from is `lab/index.html`; run `lab/check.sh` after editing it.

**Direction (24 Dec 2026):** evolve Northstar's design language. Tint is a separate system: borrow how it was made
(pick first, then build), never its look.

**Light and glass (24 Dec 2026):** the user likes the direction and asked for more gradients and glass where it makes
sense. Proposed rules: light always comes off a line or the star; glass is only for things you touch or that float over
content. Glass you touch is a gradient and an edge, with no blur. Glass that floats also blurs what is behind it, which
needs Android 12; the minimum is Android 8, so it must stay readable without blur.

**Features, not parts (25 Dec 2026):** the Northstar app moves to this system whole, but the system is not to be forced onto its old
screens. Take each feature, ask what it is for, and design it in this language, so that everything belongs together.

`lab/index.html` is round 7: eleven of Northstar's features, open on what was picked.
`lab/bundle.sh OUT.html` puts it in one file for the phone. Earlier rounds: `lab/round-6.html` (ten more components), `lab/round-5.html` (the Thread menu, reworked),
`lab/round-4.html` (the golds and the second ten),
`lab/round-3.html` (light and glass), `lab/round-2.html` (before them). `lab/base.css` holds what rounds 4 to 7 share with
the first ten picks.

| Component | Pick | Date |
|---|---|---|
| Button | Beam | 24 Dec 2026 |
| Check | Dawn | 24 Dec 2026 |
| List row | Meridian | 24 Dec 2026 |
| Switch | Travel | 24 Dec 2026 |
| View switcher | Line | 24 Dec 2026 |
| Text field | Beam | 24 Dec 2026 |
| Filters | Glass tag | 24 Dec 2026 |
| Progress | Horizon | 24 Dec 2026 |
| Empty state | Meridian | 24 Dec 2026 |
| Notice | In place | 24 Dec 2026 |
| Star colour | Old gold: `#d69a2d`, and `#996608` as text on light. `#f2c14e` and white were turned down | 24 Dec 2026 |
| Plain row | Leader | 24 Dec 2026 |
| Section header | Run-out | 24 Dec 2026 |
| Icon button | Pool | 24 Dec 2026 |
| Page with top bar | Glass bar | 24 Dec 2026 |
| Nav bar | Horizon | 24 Dec 2026 |
| Sheet | Horizon | 24 Dec 2026 |
| Full-screen sheet | Sentence | 24 Dec 2026 |
| Dialog | On the line | 24 Dec 2026 |
| Loading | Down the line | 24 Dec 2026 |
| Menu | Thread, as Branches (round 5) | 24 Dec 2026 |
| Search | Horizon | 24 Dec 2026 |
| Banner | Run-out | 24 Dec 2026 |
| Error page | Broken line | 24 Dec 2026 |
| Stepper | Scale | 24 Dec 2026 |
| Slider | Marks | 24 Dec 2026 |
| Date picker | Week | 24 Dec 2026 |
| Time picker | Across the day | 24 Dec 2026 |
| Password field | Strength | 24 Dec 2026 |
| Progress ring | Dawn | 24 Dec 2026 |
| Swipe actions | Edge light: right for Done, left for Tomorrow. Neither deletes | 24 Dec 2026 |
| Browse | Branches | 25 Dec 2026 |
| New task | One question: the horizon asks one thing at a time and moves on | 25 Dec 2026 |
| Task page | In words | 25 Dec 2026 |
| Month | Only what's there | 25 Dec 2026 |
| Repeat | Seven stars | 25 Dec 2026 |
| Board | Horizon | 25 Dec 2026 |
| One by one | Branches | 25 Dec 2026 |
| Weekly review | Horizon | 25 Dec 2026 |
| Insights | Marks | 25 Dec 2026 |
| Project colour | Dawn: the circle that fills as the project gets done takes its colour | 25 Dec 2026 |
| Home screen widget | Down the line | 25 Dec 2026 |
| How far the day is, on Today | Figure: each task is a star at its hour, and ticking draws a line through them. It stands Beside the title, because above the list it took too much room. Turned down: Tide, Daybreak; and for its place, Header, Low | 27 Dec 2026 |
| A task's actions | Hold it and they open on the list's own line (19b in round 5). Holding never deletes | 24 Dec 2026 |

All of them are built in Compose in `northstar/` (24 Dec 2026). In place needs its row on screen, so the same notice floats on glass
when the row is out of sight. The user saw that floating form on the phone and said it looks fine (24 Dec 2026).

**Made for Northstar without a pick**, and approved when the user tried Today on the phone ("This looks good", 25 Dec 2026):
the bar for several selected tasks (a horizon with the count, then the actions), the star in place of the
check on a selected task, the glass a task sits on while it is dragged, and the small star over a nav bar place with news.

## Still to design

Counted on 24 Dec 2026 from what three apps call in code (69 of Weave's 145 components, 15 in all three).

- **Still open:** keep or drop Compact rows and Completion sparkle. The user left both undecided (25 Dec 2026), so both stay.
- **Built from picked parts, no pick needed:** the lists, search and saved filters (a Sentence), settings, sign in, move to,
  plan a day, project and area editors.
- **Stays in the apps:** charts, heatmap, keypad and ready-made screens. At most one app uses each.
