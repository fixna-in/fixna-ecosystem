import type { ReactNode } from "react";
import { BrandMarkIcon } from "@/brand/brand-mark-icon";

export function AuthLayout({ children }: { children: ReactNode }) {
  return <div className="auth-layout">
    <aside className="auth-story" aria-labelledby="auth-story-title">
      <span className="story-pill">@FixnaTech</span>
      <h2 id="auth-story-title">FIXNA TECH<br /><em>Enterprise Architecture</em></h2>
      <p>Enterprise Architecture • Kafka • Spring Boot • GenAI</p>
      <div className="orbit-art" aria-hidden="true">
        <div className="orbit-ring ring-one" />
        <div className="orbit-ring ring-two" />
        <BrandMarkIcon className="orbit-core" width={67} height={67} />
        <span className="orbit-label orbit-label-one">◎ Enterprise Architecture</span>
        <span className="orbit-label orbit-label-two">↗ Spring Boot & GenAI</span>
        <span className="orbit-dot" />
      </div>
      <div className="story-footnote"><span aria-hidden="true">✦</span><div><strong>Enterprise-grade technology solutions.</strong><small>Kafka • Spring Boot • GenAI • Architecture</small></div></div>
    </aside>
    <div className="auth-panel">{children}<p className="auth-security">Your workspace. Your campaigns. Your control.</p></div>
  </div>;
}
