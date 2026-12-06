type Tmdb = (path: string, params?: Record<string, string>) => Promise<any>;
type NetflixEntry = { region: string; kind: string; rank: number; title: string };
type NetflixChart = { week: string; entries: NetflixEntry[] };
const netflixUrl = 'https://www.netflix.com/tudum/top10/data/all-weeks-countries.tsv';
let cachedChart: { expires: number; data: Promise<NetflixChart> } | undefined;

async function readNetflixChart(): Promise<NetflixChart> {
  const response = await fetch(netflixUrl, { signal: AbortSignal.timeout(8000) });
  if (!response.ok || !response.body) throw Error('Netflix chart unavailable');
  const reader = response.body.pipeThrough(new TextDecoderStream()).getReader();
  const entries: NetflixEntry[] = [];
  let week = '', remainder = '';
  try {
    while (true) {
      const { value, done } = await reader.read();
      const lines = (remainder + (value || '')).split('\n');
      remainder = done ? '' : lines.pop()!;
      for (const line of lines) {
        const [, region, date, category, rank, title] = line.trimEnd().split('\t');
        if (!/^\d{4}-\d{2}-\d{2}$/.test(date || '')) continue;
        week ||= date;
        if (date !== week) return { week, entries };
        if (title && /^(10|[1-9])$/.test(rank) && (category === 'Films' || category === 'TV')) {
          entries.push({ region, kind: category === 'Films' ? 'movie' : 'series', rank: Number(rank), title });
        }
      }
      if (done) break;
    }
    if (entries.length) return { week, entries };
    throw Error('Empty Netflix chart');
  } finally {
    await reader.cancel().catch(() => {});
  }
}

function netflixChart() {
  if (!cachedChart || cachedChart.expires <= Date.now()) {
    const data = readNetflixChart();
    cachedChart = { expires: Date.now() + 3600000, data };
    data.catch(() => { if (cachedChart?.data === data) cachedChart = undefined; });
  }
  return cachedChart.data;
}

function normalized(title: string) {
  return title.normalize('NFKD').replace(/\p{M}/gu, '').toLowerCase().replace(/[^\p{L}\p{N}]/gu, '');
}

export async function weeklyPlatform(kind: string, provider: string, region: string, lang: Record<string, string>,
  get: Tmdb, scoped: (rows: any[], kind: string) => Promise<any[]>) {
  const tmdbKind = kind === 'series' ? 'tv' : 'movie';
  if (provider === 'netflix') {
    try {
      const chart = await netflixChart();
      const entries = chart.entries.filter(entry => entry.region === region && entry.kind === kind).sort((a, b) => a.rank - b.rank);
      const resolved = await Promise.all(entries.map(async entry => {
        const result = await get('/search/' + tmdbKind, { ...lang, query: entry.title, include_adult: 'false' });
        const title = normalized(entry.title);
        const matches = (result.results || []).filter((row: any) =>
          !row.adult && row.id && [row.name, row.title, row.original_name, row.original_title]
            .some(name => name && normalized(name) === title));
        const available = matches.length > 1 ? await scoped(matches, kind) : matches;
        const match = available.length === 1 ? available[0] : null;
        return match && { ...match, weeklyRank: entry.rank };
      }));
      const ids = new Set<number>();
      const rows = resolved.filter(row => row && !ids.has(row.id) && ids.add(row.id));
      if (rows.length) return { rows, source: 'netflix', week: chart.week };
    } catch { /* The weekly TMDB list remains available if Netflix is unreachable. */ }
  }

  const pages = await Promise.all([1, 2, 3].map(page =>
    get('/trending/' + tmdbKind + '/week', { ...lang, page: String(page) })));
  const rows: any[] = [];
  for (const page of pages) {
    rows.push(...await scoped(page.results || [], kind));
    if (rows.length >= 10) break;
  }
  return { rows: [...new Map(rows.map(row => [row.id, row])).values()].slice(0, 10), source: 'tmdb', week: '' };
}
