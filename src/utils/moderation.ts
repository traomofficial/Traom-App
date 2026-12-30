export const COMMUNITY_BAN_DURATION_MS = 2 * 60 * 1000;

export interface ModerationResult {
  isAbusive: boolean;
  matchedTerm: string;
}

const EXACT_ABUSE_WORDS = new Set([
  'fuck', 'fucker', 'fuckers', 'fucking', 'fucked', 'fucks', 'fuckoff', 'fuk', 'fck', 'fvck', 'phuck',
  'motherfucker', 'motherfucking', 'mf', 'mofo', 'shit', 'shitty', 'bullshit', 'dipshit', 'horseshit',
  'bitch', 'bitches', 'bitching', 'biatch', 'asshole', 'arsehole', 'dumbass', 'jackass', 'bastard',
  'bastards', 'dick', 'dickhead', 'cock', 'cocksucker', 'pussy', 'cunt', 'whore', 'slut', 'prick',
  'wanker', 'tosser', 'douche', 'douchebag', 'nigger', 'nigga', 'fag', 'faggot', 'retard', 'retarded',
  'wtf', 'stfu', 'kys', 'porn', 'blowjob', 'handjob',
  'mc', 'bc', 'bkl', 'mkc', 'bkc', 'bsdk', 'madarchod', 'maadarchod', 'mdrchd', 'bhenchod', 'behenchod',
  'bhnchd', 'behnchod', 'chutiya', 'chutiye', 'chutiyapa', 'chtiya', 'chtya', 'bhosdike', 'bhosadike',
  'bhosdi', 'bhosda', 'gandu', 'gaandu', 'gaand', 'gand', 'gandmara', 'lund', 'lauda', 'lavda', 'laude',
  'lawda', 'lawde', 'lodu', 'laudu', 'chut', 'choot', 'chootiya', 'randi', 'raand', 'harami', 'haramkhor',
  'haramzada', 'haramzadi', 'kamina', 'kamine', 'kaminey', 'kutta', 'kutti', 'kutte', 'saala', 'saale',
  'saali', 'chinal', 'chinaal', 'jhatu', 'jhaatu', 'tatti', 'suar', 'suwar', 'betichod', 'bhadwa', 'bhadwe',
]);

const SUBSTRING_ABUSE_ROOTS = [
  'motherfuck', 'fuck', 'bitch', 'asshole', 'arsehole', 'bastard', 'bullshit', 'dipshit', 'cocksucker',
  'dickhead', 'douchebag', 'faggot', 'nigger', 'nigga', 'madarchod', 'maadarchod', 'bhenchod', 'behenchod',
  'betichod', 'bhosdike', 'bhosadike', 'bhosda', 'chutiya', 'chutiyapa', 'haramkhor', 'haramzada', 'gandu',
];

const MULTI_WORD_PHRASES = [
  'maa ki chut', 'ma ki chut', 'teri maa', 'behen ki', 'bhen ki', 'tera baap',
  'ullu ka pattha', 'son of a bitch', 'piece of shit', 'go fuck yourself',
  'fuck you', 'fuck off', 'suck my dick',
];

const DEVANAGARI_ABUSE_WORDS = [
  'चूतिया', 'मादरचोद', 'बहनचोद', 'भोसड़ीके', 'गांडू', 'रंडी', 'हरामी', 'कमीना', 'लौड़ा', 'लंड',
];

function mapLeet(input: string): string {
  return input
    .replace(/[@4]/g, 'a')
    .replace(/3/g, 'e')
    .replace(/[1!]/g, 'i')
    .replace(/0/g, 'o')
    .replace(/[$5]/g, 's')
    .replace(/[7+]/g, 't');
}

function expandMasked(part: string): string[] {
  if (!part.includes('*') && !part.includes('.')) return [];
  const results = [mapLeet(part).replace(/[^a-z0-9]/g, '')];
  if ((part.match(/\*/g) || []).length === 1) {
    for (const v of ['a', 'e', 'i', 'o', 'u']) {
      results.push(mapLeet(part.replace('*', v)).replace(/[^a-z0-9]/g, ''));
    }
  }
  return results.filter(Boolean);
}

export function inspectCommunityText(raw: string): ModerationResult {
  if (!raw || !raw.trim()) return { isAbusive: false, matchedTerm: '' };
  for (const h of DEVANAGARI_ABUSE_WORDS) {
    if (raw.includes(h)) return { isAbusive: true, matchedTerm: h };
  }
  const normalized = raw.normalize('NFD').replace(/[\u0300-\u036f]/g, '').toLowerCase();
  const rawTokens = normalized.split(/\s+/).map((t) => t.replace(/^[^a-z0-9@!$*+]+|[^a-z0-9@!$*+]+$/g, '')).filter(Boolean);
  const normTokens: string[] = [];
  let frag = '';
  const frags: string[] = [];

  for (const token of rawTokens) {
    const parts = token.split(/[-_/\\,;:|]+/).filter(Boolean);
    for (const part of parts) {
      const alphaNum = mapLeet(part).replace(/[^a-z0-9]/g, '');
      if (!alphaNum) continue;
      const candidates = Array.from(
        new Set([
          alphaNum,
          alphaNum.replace(/(.)\1{2,}/g, '$1$1'),
          alphaNum.replace(/(.)\1+/g, '$1'),
          ...expandMasked(part),
        ]),
      );
      for (const c of candidates) {
        if (EXACT_ABUSE_WORDS.has(c)) return { isAbusive: true, matchedTerm: c };
        for (const root of SUBSTRING_ABUSE_ROOTS) {
          if (c.includes(root)) return { isAbusive: true, matchedTerm: root };
        }
      }
      normTokens.push(alphaNum);
      if (alphaNum.length === 1 && /[a-z]/.test(alphaNum)) {
        frag += alphaNum;
      } else {
        if (frag.length >= 2) frags.push(frag);
        frag = '';
      }
    }
  }
  if (frag.length >= 2) frags.push(frag);
  for (const joined of frags) {
    const single = joined.replace(/(.)\1+/g, '$1');
    if (EXACT_ABUSE_WORDS.has(joined) || EXACT_ABUSE_WORDS.has(single)) {
      return { isAbusive: true, matchedTerm: joined };
    }
    for (const root of SUBSTRING_ABUSE_ROOTS) {
      if (joined.includes(root) || single.includes(root)) return { isAbusive: true, matchedTerm: root };
    }
  }
  if (normTokens.length >= 2) {
    const sentence = normTokens.join(' ');
    for (const phrase of MULTI_WORD_PHRASES) {
      if (sentence.includes(phrase)) return { isAbusive: true, matchedTerm: phrase };
    }
  }
  return { isAbusive: false, matchedTerm: '' };
}

export function formatBanCountdown(remainingSeconds: number): string {
  const safe = Math.max(0, Math.floor(remainingSeconds));
  const mins = Math.floor(safe / 60);
  const secs = safe % 60;
  return `${String(mins).padStart(2, '0')}:${String(secs).padStart(2, '0')}`;
}
