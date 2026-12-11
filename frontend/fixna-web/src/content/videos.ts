/**
 * Homepage video showcase (nitmonk-style "watch" section).
 *
 * Add a card by pasting a YouTube video ID (or watch/short URL) below —
 * thumbnails, watch links, and the click-to-play embeds are derived
 * automatically. Leave `videos` empty to show only the channel card.
 * Do not invent IDs: every entry must be a real video on the channel.
 */

/** Fixna Tech on YouTube (@fixnatech). */
export const YOUTUBE_CHANNEL_URL = "https://www.youtube.com/@fixnatech";
export const YOUTUBE_CHANNEL_NAME = "Fixna Tech on YouTube";

export type FeaturedVideo = {
  /** YouTube video ID, or a full watch/share URL — normalized at render. */
  id: string;
  title: string;
  description: string;
  /** e.g. "24 hours" / "18 min" — shown as a badge on the thumbnail. */
  duration?: string;
  /** e.g. "Recorded" / "New" — shown as a badge on the thumbnail. */
  badge?: string;
};

/**
 * Featured videos for the homepage grid. Intentionally empty until real
 * channel videos are listed here — the section renders the channel card in
 * the meantime so the homepage never links to a guessed/placeholder video.
 */
export const featuredVideos: FeaturedVideo[] = [
  // Example (paste a real ID/URL to enable):
  // {
  //   id: "VIDEO_ID",
  //   title: "Video title",
  //   description: "One-line summary shown under the thumbnail.",
  //   duration: "18 min",
  // },
];

const VIDEO_ID_RE = /^[A-Za-z0-9_-]{11}$/;

/**
 * A real YouTube ID is an opaque 11-char token, never an English slug.
 * Strings like "not-a-video" happen to be 11 chars from the ID alphabet,
 * so format alone can't tell them apart — reject kebab-case word slugs
 * (all-lowercase words joined by hyphens) as placeholders/typos. Real IDs
 * are effectively never all-lowercase hyphenated words.
 */
function isVideoId(value: string): boolean {
  return VIDEO_ID_RE.test(value) && !/^[a-z]+(?:-[a-z]+)+$/.test(value);
}

/**
 * Accepts a bare 11-char video ID or common YouTube URL shapes
 * (watch?v=, youtu.be/, embed/, shorts/) and returns the bare ID, or null
 * when the value can't be resolved to a valid ID.
 */
export function normalizeVideoId(value: string): string | null {
  const trimmed = value.trim();
  if (isVideoId(trimmed)) return trimmed;
  try {
    const url = new URL(trimmed);
    const host = url.hostname.replace(/^www\./, "").replace(/^m\./, "");
    if (host === "youtu.be") {
      const id = url.pathname.split("/").filter(Boolean)[0] ?? "";
      return isVideoId(id) ? id : null;
    }
    if (host === "youtube.com" || host === "youtube-nocookie.com") {
      const fromQuery = url.searchParams.get("v") ?? "";
      if (isVideoId(fromQuery)) return fromQuery;
      const segments = url.pathname.split("/").filter(Boolean);
      const candidate = segments[0] === "embed" || segments[0] === "shorts" ? segments[1] ?? "" : "";
      return isVideoId(candidate) ? candidate : null;
    }
  } catch {
    /* not a URL — fall through to null */
  }
  return null;
}

/** Canonical watch-page URL for a (possibly URL-shaped) video reference. */
export function youtubeWatchUrl(id: string): string | null {
  const videoId = normalizeVideoId(id);
  return videoId ? `https://www.youtube.com/watch?v=${videoId}` : null;
}

/**
 * Standard YouTube thumbnail for a video. `hqdefault` (480x360) is the
 * reliable always-available size; `maxresdefault` 404s for many videos.
 */
export function youtubeThumbnailUrl(id: string): string | null {
  const videoId = normalizeVideoId(id);
  return videoId ? `https://img.youtube.com/vi/${videoId}/hqdefault.jpg` : null;
}

/** Privacy-enhanced embed URL with autoplay (used only after a click). */
export function youtubeEmbedUrl(id: string): string | null {
  const videoId = normalizeVideoId(id);
  return videoId
    ? `https://www.youtube-nocookie.com/embed/${videoId}?autoplay=1&rel=0`
    : null;
}