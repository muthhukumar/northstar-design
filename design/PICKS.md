# Weave 2.0 picks

What the user has chosen for Weave 2.0. Change a pick only when the user picks again.
The page to pick from is `lab/index.html`; run `lab/check.sh` after editing it.

**Direction (24 Dec 2026):** evolve Northstar's design language. Tint is a separate system: borrow how it was made
(pick first, then build), never its look.

**Light and glass (24 Dec 2026):** the user likes the direction and asked for more gradients and glass where it makes
sense. Proposed rules: light always comes off a line or the star; glass is only for things you touch or that float over
content. Glass you touch is a gradient and an edge, with no blur. Glass that floats also blurs what is behind it, which
needs Android 12; Weave's minimum is Android 8, so it must stay readable without blur.

`lab/index.html` is round 6: ten more components, open on what was picked. Earlier rounds: `lab/round-5.html` (the Thread menu, reworked),
`lab/round-4.html` (the golds and the second ten),
`lab/round-3.html` (light and glass), `lab/round-2.html` (before them). `lab/base.css` holds what rounds 4 to 6 share with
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
| A task's actions | Hold it and they open on the list's own line (19b in round 5). Holding never deletes | 24 Dec 2026 |

All of them are built in Compose in `v2/` (24 Dec 2026). In place needs its row on screen, so the same notice floats on glass
when the row is out of sight. The user saw that floating form on the phone and said it looks fine (24 Dec 2026).

**Made for Northstar, never picked** (24 Dec 2026): show these to the user with the Today screen, and change what they
don't like. The bar for several selected tasks (a horizon with the count, then the actions), the star in place of the
check on a selected task, the glass a task sits on while it is dragged, and the small star over a nav bar place with news.

## Still to design

Counted on 24 Dec 2026 from what Seal, Braine and Northstar call in code (69 of 145 documented components, 15 in all three).

- **Nothing is waiting for a pick.** The next components come from what an app needs when it moves over.
- **Stays in the apps:** charts, heatmap, keypad and ready-made screens. At most one app uses each.
