import { describe, expect, it } from "vitest";
import {
  normalizeVideoId,
  youtubeEmbedUrl,
  youtubeThumbnailUrl,
  youtubeWatchUrl,
} from "./videos";

const ID = "dQw4w9WgXcQ";

describe("normalizeVideoId", () => {
  it("accepts a bare 11-character ID", () => {
    expect(normalizeVideoId(ID)).toBe(ID);
    expect(normalizeVideoId(`  ${ID}  `)).toBe(ID);
  });

  it.each([
    `https://www.youtube.com/watch?v=${ID}`,
    `https://www.youtube.com/watch?t=42s&v=${ID}`,
    `https://youtu.be/${ID}?si=abc`,
    `https://www.youtube.com/embed/${ID}`,
    `https://www.youtube.com/shorts/${ID}`,
    `https://m.youtube.com/watch?v=${ID}`,
  ])("accepts %s", (value) => {
    expect(normalizeVideoId(value)).toBe(ID);
  });

  it.each([
    "",
    "not-a-video",
    "hello-world",
    "https://example.com/watch?v=" + ID,
    "https://www.youtube.com/watch?v=tooshort",
    "https://youtu.be/",
  ])("rejects %s", (value) => {
    expect(normalizeVideoId(value)).toBeNull();
  });
});

describe("derived YouTube URLs", () => {
  it("builds watch, thumbnail, and nocookie embed URLs", () => {
    expect(youtubeWatchUrl(ID)).toBe(`https://www.youtube.com/watch?v=${ID}`);
    expect(youtubeThumbnailUrl(ID)).toBe(`https://img.youtube.com/vi/${ID}/hqdefault.jpg`);
    expect(youtubeEmbedUrl(ID)).toBe(
      `https://www.youtube-nocookie.com/embed/${ID}?autoplay=1&rel=0`,
    );
  });

  it("normalizes URL-shaped input before building", () => {
    expect(youtubeWatchUrl(`https://youtu.be/${ID}`)).toBe(
      `https://www.youtube.com/watch?v=${ID}`,
    );
  });

  it("returns null for unresolvable input", () => {
    expect(youtubeWatchUrl("nope")).toBeNull();
    expect(youtubeThumbnailUrl("nope")).toBeNull();
    expect(youtubeEmbedUrl("nope")).toBeNull();
  });
});