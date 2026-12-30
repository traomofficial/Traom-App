export interface StoryMusicTrack {
  id: string;
  title: string;
  artist: string;
  vibe: string;
  category: string;
  durationLabel: string;
  lyricLine: string;
  isTrending?: boolean;
}

export const MUSIC_CATEGORIES = ['For you', 'Trending', 'Bollywood', 'Punjabi', 'Travel', 'Lofi', 'English'] as const;

export const STORY_MUSIC_CATALOG: StoryMusicTrack[] = [
  {
    id: 'tr_ilahi',
    title: 'Ilahi',
    artist: 'Arijit Singh, Pritam',
    vibe: 'ROADTRIP CLASSIC',
    category: 'Travel',
    durationLabel: '3:48',
    lyricLine: 'Shaamein malang si, raatein surang si...',
    isTrending: true,
  },
  {
    id: 'tr_safarnama',
    title: 'Safarnama',
    artist: 'Lucky Ali, A.R. Rahman',
    vibe: 'SUNSET DRIVE',
    category: 'Travel',
    durationLabel: '4:11',
    lyricLine: 'O safarnama, sawaalon ka safarnama...',
    isTrending: true,
  },
  {
    id: 'tr_ashke',
    title: 'Ashke',
    artist: 'Karan Aujla, MXRCI',
    vibe: 'AUJLA SZN • TRENDING',
    category: 'Punjabi',
    durationLabel: '3:04',
    lyricLine: 'Chalde ne qafile pahadan wali road te...',
    isTrending: true,
  },
  {
    id: 'tr_khwab',
    title: 'Khwabon Ke Parindey',
    artist: 'Alyssa Mendonsa, Mohit Chauhan',
    vibe: 'HIGHWAY ANTHEM',
    category: 'Travel',
    durationLabel: '4:13',
    lyricLine: 'Ude khule aasmaan mein khwabon ke parindey...',
  },
  {
    id: 'tr_kesariya',
    title: 'Kesariya (Travel Edit)',
    artist: 'Arijit Singh',
    vibe: 'ROMANTIC BOLLYWOOD',
    category: 'Bollywood',
    durationLabel: '4:28',
    lyricLine: 'Kesariya tera ishq hai piya...',
    isTrending: true,
  },
  {
    id: 'tr_lofi_chai',
    title: 'Midnight Mountain Lofi',
    artist: 'TRAOM Soundscapes',
    vibe: 'CHILL BEATS',
    category: 'Lofi',
    durationLabel: '2:56',
    lyricLine: 'Soft pine wind & distant bonfire crackle...',
  },
  {
    id: 'tr_goa_breeze',
    title: 'Coastal Sunset Lo-Fi',
    artist: 'Arabian Drift',
    vibe: 'BEACH CHILL',
    category: 'Lofi',
    durationLabel: '3:18',
    lyricLine: 'Golden waves fading past Chapora cliff...',
  },
  {
    id: 'tr_lover',
    title: 'Wavy',
    artist: 'Karan Aujla',
    vibe: 'PUNJABI HITS',
    category: 'Punjabi',
    durationLabel: '2:42',
    lyricLine: 'Vibes wavy, cruisin with the crew...',
  },
  {
    id: 'tr_starboy',
    title: 'Blinding Lights',
    artist: 'The Weeknd',
    vibe: 'NIGHT HIGHWAY',
    category: 'English',
    durationLabel: '3:20',
    lyricLine: 'I said, ooh, I’m blinded by the lights...',
    isTrending: true,
  },
  {
    id: 'tr_phir_se',
    title: 'Phir Se Ud Chala',
    artist: 'Mohit Chauhan',
    vibe: 'MOUNTAIN ESCAPE',
    category: 'Bollywood',
    durationLabel: '4:31',
    lyricLine: 'Kisi manzar par main ruka nahi...',
  },
  {
    id: 'tr_kahan',
    title: 'Waqt Ki Baatein',
    artist: 'Dream Note',
    vibe: 'ACOUSTIC INDIE',
    category: 'For you',
    durationLabel: '4:02',
    lyricLine: 'Waqt ki baatein hain, sab badal jayega...',
  },
  {
    id: 'tr_yellow',
    title: 'Yellow (Acoustic)',
    artist: 'Coldplay',
    vibe: 'STARGAZING',
    category: 'English',
    durationLabel: '4:26',
    lyricLine: 'Look at the stars, look how they shine for you...',
  },
];
