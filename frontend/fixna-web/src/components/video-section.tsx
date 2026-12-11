"use client";

import { useState } from "react";
import {
  featuredVideos,
  youtubeEmbedUrl,
  youtubeThumbnailUrl,
  youtubeWatchUrl,
  YOUTUBE_CHANNEL_NAME,
  YOUTUBE_CHANNEL_URL,
  type FeaturedVideo,
} from "@/content/videos";

/**
 * Click-to-play YouTube card ("lite facade"): renders the standard
 * thumbnail + play button first, so no YouTube request, cookie, or tracker
 * happens until the visitor explicitly chooses to play. The privacy-
 * enhanced nocookie embed replaces the facade on click.
 */
function VideoCard({ video }: { video: FeaturedVideo }) {
  const [playing, setPlaying] = useState(false);
  const embedUrl = youtubeEmbedUrl(video.id);
  const watchUrl = youtubeWatchUrl(video.id);
  const thumbnailUrl = youtubeThumbnailUrl(video.id);
  if (!embedUrl || !watchUrl || !thumbnailUrl) return null;

  return (
    <article className="video-card">
      {playing ? (
        <iframe
          className="video-frame"
          src={embedUrl}
          title={video.title}
          loading="lazy"
          allow="accelerometer; autoplay; encrypted-media; gyroscope; picture-in-picture; web-share"
          allowFullScreen
          referrerPolicy="strict-origin-when-cross-origin"
        />
      ) : (
        <button
          type="button"
          className="video-facade"
          onClick={() => setPlaying(true)}
          aria-label={`Play video: ${video.title}`}
        >
          {/* Standard YouTube thumbnail — plain <img> so static export and
              Turbopack builds need no remote-image configuration. */}
          {/* eslint-disable-next-line @next/next/no-img-element */}
          <img
            className="video-thumb"
            src={thumbnailUrl}
            alt=""
            width={480}
            height={360}
            loading="lazy"
          />
          <span className="video-badges">
            {video.duration ? <span className="video-badge">{video.duration}</span> : null}
            {video.badge ? (
              <span className="video-badge video-badge--accent">{video.badge}</span>
            ) : null}
          </span>
          <span className="video-play" aria-hidden="true">
            <svg width="22" height="22" viewBox="0 0 24 24" fill="currentColor" aria-hidden="true">
              <path d="M8 5.14v13.72c0 .8.87 1.3 1.56.88l10.5-6.86a1.02 1.02 0 0 0 0-1.76L9.56 4.26A1.02 1.02 0 0 0 8 5.14Z" />
            </svg>
          </span>
        </button>
      )}
      <div className="video-card__body">
        <h3>
          <a href={watchUrl} target="_blank" rel="noreferrer">
            {video.title}
          </a>
        </h3>
        <p>{video.description}</p>
        {playing ? (
          <button type="button" className="video-watch-link" onClick={() => setPlaying(false)}>
            ▸ Replay
          </button>
        ) : (
          <button type="button" className="video-watch-link" onClick={() => setPlaying(true)}>
            ▸ Watch now
          </button>
        )}
      </div>
    </article>
  );
}

/**
 * Homepage video section modeled on nitmonk.com: a credibility stats strip
 * followed by a "watch" grid of video cards with duration badges, and a
 * channel card linking to YouTube when no featured videos are listed yet.
 * Stats reuse claims already made elsewhere on the site — nothing invented.
 */
export function VideoSection() {
  return (
    <section className="section video-section" aria-labelledby="videos-title">
      <div className="container">
        <div className="video-stats" aria-label="Fixna at a glance">
          <p className="video-stats__kicker">
            Built by an engineering team that ships production software
          </p>
          <dl className="video-stats__grid">
            <div>
              <dt>Java · Spring Boot · Next.js</dt>
              <dd>Core engineering stack</dd>
            </div>
            <div>
              <dt>5 products</dt>
              <dd>Live in the Fixna ecosystem</dd>
            </div>
            <div>
              <dt>Architecture to AI</dt>
              <dd>Consulting, cloud &amp; automation</dd>
            </div>
            <div>
              <dt>End to end</dt>
              <dd>Design, build &amp; operate</dd>
            </div>
          </dl>
        </div>

        <div className="section-heading">
          <p className="eyebrow">Watch Fixna</p>
          <h2 id="videos-title">Learn with Fixna Tech on YouTube</h2>
          <p>
            Practical walkthroughs on architecture, engineering, and the
            products we build — videos from the official Fixna Tech channel,
            playable right here.
          </p>
        </div>

        <div className="grid card-grid-3 video-grid">
          {featuredVideos.map((video) => (
            <VideoCard key={video.id} video={video} />
          ))}

          <article className="video-card video-card--channel">
            <div className="video-card__channel-badge" aria-hidden="true">
              <svg width="34" height="24" viewBox="0 0 28 20" aria-hidden="true">
                <rect width="28" height="20" rx="5" fill="currentColor" opacity="0.16" />
                <path d="M11.5 5.5v9l8-4.5-8-4.5Z" fill="currentColor" />
              </svg>
              <span>Fixna Tech</span>
            </div>
            <div className="video-card__body">
              <h3>More on the Fixna Tech channel</h3>
              <p>
                Browse every Fixna Tech video on YouTube — product
                walkthroughs, architecture explainers, and engineering
                deep-dives.
              </p>
              <a
                className="video-watch-link"
                href={YOUTUBE_CHANNEL_URL}
                target="_blank"
                rel="noreferrer"
              >
                ▸ {YOUTUBE_CHANNEL_NAME}
              </a>
            </div>
          </article>
        </div>
      </div>
    </section>
  );
}