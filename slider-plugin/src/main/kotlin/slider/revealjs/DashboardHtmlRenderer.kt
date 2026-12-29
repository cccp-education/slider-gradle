package slider.revealjs

/**
 * Pure generator for the presentations home page (`index.html`).
 *
 * The page is self-contained (no CDN dependency) and server-side rendered:
 * every deck is a card with a direct link, a small inline script filters the
 * cards by name, and a theme selector (light / dark / high-contrast, persisted
 * in `localStorage` under `preferred-theme`, system preference fallback)
 * follows the Bakery convention. The output is deterministic for a given
 * slide list.
 */
public object DashboardHtmlRenderer {
    public fun render(
        slides: List<SlideMetadata>,
        title: String = "Presentations",
    ): String {
        val sorted = HubDeckGrouper.order(slides)
        val safeTitle = escapeHtml(title)
        val languages =
            sorted
                .map { it.language }
                .filter { it.isNotBlank() }
                .distinct()
                .sorted()
        val languageOptions =
            languages.joinToString("\n") { language ->
                """        <option value="${escapeAttr(language)}">${escapeHtml(language)}</option>"""
            }
        val cards =
            if (sorted.isEmpty()) {
                """<p class="empty">No presentation found. Add <code>.adoc</code> files under <code>slides/misc/</code> to get started.</p>"""
            } else {
                sorted.joinToString("\n") { slide ->
                    card(slide)
                }
            }
        return buildString {
            appendLine("<!DOCTYPE html>")
            appendLine("""<html lang="en" data-bs-theme="light">""")
            appendLine("<head>")
            appendLine("""  <meta charset="UTF-8">""")
            appendLine("""  <meta name="viewport" content="width=device-width, initial-scale=1.0">""")
            appendLine("  <title>$safeTitle</title>")
            appendLine("""  <link rel="stylesheet" href="print.css" media="print">""")
            appendLine("  <style>")
            appendLine(
                """
                :root { color-scheme: light; --bg:#f8fafc; --card:#ffffff; --text:#0f172a; --muted:#475569; --accent:#0369a1; --border:#cbd5e1; }
                [data-bs-theme="dark"] { color-scheme: dark; --bg:#0f172a; --card:#1e293b; --text:#e2e8f0; --muted:#94a3b8; --accent:#38bdf8; --border:#334155; }
                [data-bs-theme="high-contrast"] { color-scheme: dark; --bg:#000000; --card:#000000; --text:#ffffff; --muted:#ffe600; --accent:#ffe600; --border:#ffffff; }
                * { box-sizing: border-box; }
                body { margin:0; font-family: Inter, system-ui, -apple-system, sans-serif; background:var(--bg); color:var(--text); }
                header { max-width:1100px; margin:0 auto; padding:3rem 1.5rem 1.5rem; }
                h1 { margin:0 0 .5rem; font-size:2rem; color:var(--accent); }
                .count { color:var(--muted); margin:0 0 1.5rem; }
                .toolbar { display:flex; flex-wrap:wrap; gap:.75rem; align-items:center; }
                input[type=search], select { padding:.75rem 1rem; border-radius:10px; border:1px solid var(--border); background:var(--card); color:var(--text); font-size:1rem; }
                input[type=search] { width:100%; max-width:420px; }
                label.theme-label { color:var(--muted); font-size:.9rem; }
                main { max-width:1100px; margin:0 auto; padding:0 1.5rem 3rem; display:grid; gap:1rem; grid-template-columns:repeat(auto-fill, minmax(240px, 1fr)); }
                .card { display:flex; flex-direction:column; gap:1.25rem; padding:1.25rem; border-radius:12px; border:1px solid var(--border); background:var(--card); color:var(--text); text-decoration:none; transition:transform .15s ease, border-color .15s ease; }
                .card:hover { transform:translateY(-3px); border-color:var(--accent); }
                .card-title { font-weight:700; word-break:break-word; }
                .card-open { color:var(--accent); font-size:.9rem; }
                .card-thumb { width:100%; height:auto; border-radius:8px; border:1px solid var(--border); }
                .card-desc { color:var(--muted); font-size:.9rem; }
                .card-info { display:flex; gap:.5rem; flex-wrap:wrap; color:var(--muted); font-size:.8rem; }
                .card-tags { display:flex; gap:.35rem; flex-wrap:wrap; }
                .card-tag { font-size:.75rem; padding:.15rem .45rem; border-radius:999px; border:1px solid var(--border); color:var(--accent); }
                .empty { grid-column:1 / -1; color:var(--muted); }
                .hidden { display:none; }
                """.trimIndent().prependIndent("    "),
            )
            appendLine("  </style>")
            appendLine("</head>")
            appendLine("<body>")
            appendLine("  <header>")
            appendLine("    <h1>$safeTitle</h1>")
            appendLine("""    <p class="count">${sorted.size} presentation${if (sorted.size == 1) "" else "s"}</p>""")
            appendLine("""    <div class="toolbar">""")
            appendLine("""      <input id="filter" type="search" placeholder="Filter presentations…" aria-label="Filter presentations">""")
            appendLine("""      <label class="theme-label" for="theme-select">Theme</label>""")
            appendLine("""      <select id="theme-select" aria-label="Interface theme">""")
            appendLine("""        <option value="light">Light</option>""")
            appendLine("""        <option value="dark">Dark</option>""")
            appendLine("""        <option value="high-contrast">High contrast</option>""")
            appendLine("""      </select>""")
            appendLine("""      <label class="theme-label" for="lang-filter">Language</label>""")
            appendLine("""      <select id="lang-filter" aria-label="Filter by language">""")
            appendLine("""        <option value="">All</option>""")
            appendLine(languageOptions)
            appendLine("""      </select>""")
            appendLine("""      <label class="theme-label" for="sort-select">Sort</label>""")
            appendLine("""      <select id="sort-select" aria-label="Sort presentations">""")
            appendLine("""        <option value="name">Name</option>""")
            appendLine("""        <option value="title">Title</option>""")
            appendLine("""        <option value="date">Date</option>""")
            appendLine("""        <option value="language">Language</option>""")
            appendLine("""      </select>""")
            appendLine("""    </div>""")
            appendLine("  </header>")
            appendLine("  <main id=\"grid\">")
            appendLine(cards)
            appendLine("  </main>")
            appendLine("  <script>")
            appendLine(
                """
                const THEME_STORAGE_KEY = 'preferred-theme';
                const THEMES = ['light', 'dark', 'high-contrast'];
                const themeSelect = document.getElementById('theme-select');
                const root = document.documentElement;

                function applyTheme(theme) {
                  if (!THEMES.includes(theme)) return;
                  root.setAttribute('data-bs-theme', theme);
                  if (themeSelect) themeSelect.value = theme;
                }

                (function initTheme() {
                  const saved = localStorage.getItem(THEME_STORAGE_KEY);
                  if (saved && THEMES.includes(saved)) {
                    applyTheme(saved);
                  } else {
                    applyTheme(window.matchMedia?.('(prefers-color-scheme: dark)').matches ? 'dark' : 'light');
                  }
                })();

                themeSelect?.addEventListener('change', () => {
                  const theme = themeSelect.value;
                  applyTheme(theme);
                  localStorage.setItem(THEME_STORAGE_KEY, theme);
                });

                window.matchMedia?.('(prefers-color-scheme: dark)').addEventListener('change', (event) => {
                  if (!localStorage.getItem(THEME_STORAGE_KEY)) {
                    applyTheme(event.matches ? 'dark' : 'light');
                  }
                });

                const input = document.getElementById('filter');
                const langFilter = document.getElementById('lang-filter');
                const sortSelect = document.getElementById('sort-select');
                const grid = document.getElementById('grid');
                function applyFilters() {
                  const query = input.value.trim().toLowerCase();
                  const language = langFilter ? langFilter.value : '';
                  Array.from(document.querySelectorAll('.card')).forEach((card) => {
                    const matchQuery = (card.dataset.search || card.dataset.name).includes(query);
                    const matchLanguage = !language || card.dataset.language === language;
                    card.classList.toggle('hidden', !(matchQuery && matchLanguage));
                  });
                }
                function applySort() {
                  const key = sortSelect ? sortSelect.value : 'name';
                  const cards = Array.from(grid.querySelectorAll('.card'));
                  cards.sort((a, b) => {
                    if (key === 'date') return (b.dataset.date || '').localeCompare(a.dataset.date || '') || a.dataset.name.localeCompare(b.dataset.name);
                    if (key === 'language') return (a.dataset.language || '').localeCompare(b.dataset.language || '') || a.dataset.name.localeCompare(b.dataset.name);
                    if (key === 'title') return (a.dataset.title || a.dataset.name).localeCompare(b.dataset.title || b.dataset.name);
                    return a.dataset.name.localeCompare(b.dataset.name);
                  });
                  cards.forEach((card) => grid.appendChild(card));
                }
                input.addEventListener('input', applyFilters);
                langFilter?.addEventListener('change', applyFilters);
                sortSelect?.addEventListener('change', applySort);
                """.trimIndent().prependIndent("    "),
            )
            appendLine("  </script>")
            appendLine("</body>")
            appendLine("</html>")
        }
    }

    private fun card(slide: SlideMetadata): String {
        val name = escapeHtml(slide.name)
        val title = escapeHtml(slide.title.ifBlank { slide.name })
        val href = escapeAttr(slide.filename)
        val search = escapeAttr((listOf(slide.name, slide.title, slide.description) + slide.tags).joinToString(" ").lowercase())
        val thumbnail =
            if (slide.thumbnail.isNotBlank()) {
                """        <img class="card-thumb" src="${escapeAttr(slide.thumbnail)}" alt="$title"><br>"""
            } else {
                ""
            }
        val description =
            if (slide.description.isNotBlank()) {
                """        <span class="card-desc">${escapeHtml(slide.description)}</span>"""
            } else {
                ""
            }
        val meta =
            listOfNotNull(
                slide.language.takeIf { it.isNotBlank() }?.let { "<span class=\"card-meta\">${escapeHtml(it)}</span>" },
                slide.date.takeIf { it.isNotBlank() }?.let { "<span class=\"card-meta\">${escapeHtml(it)}</span>" },
            ).joinToString(" ")
        val tags =
            if (slide.tags.isNotEmpty()) {
                slide.tags.joinToString(" ") { tag -> """<span class="card-tag">${escapeHtml(tag)}</span>""" }
            } else {
                ""
            }
        val base = escapeAttr(HubDeckGrouper.baseName(slide))
        val sortTitle = escapeAttr(slide.title.ifBlank { slide.name }.lowercase())
        return buildString {
            appendLine(
                """      <a class="card" href="$href" data-name="${escapeAttr(slide.name.lowercase())}" """ +
                    """data-base="$base" data-language="${escapeAttr(slide.language)}" """ +
                    """data-title="$sortTitle" data-date="${escapeAttr(slide.date)}" data-search="$search">""",
            )
            if (thumbnail.isNotEmpty()) appendLine(thumbnail)
            appendLine("        <span class=\"card-title\">$title</span>")
            if (description.isNotBlank()) appendLine(description)
            if (meta.isNotBlank()) appendLine("        <span class=\"card-info\">$meta</span>")
            if (tags.isNotBlank()) appendLine("        <span class=\"card-tags\">$tags</span>")
            appendLine("""        <span class="card-open">Open &rarr;</span>""")
            append("      </a>")
        }
    }

    internal fun escapeHtml(value: String): String =
        value
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&#39;")

    internal fun escapeAttr(value: String): String = escapeHtml(value)
}
