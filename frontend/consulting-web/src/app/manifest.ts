import type { MetadataRoute } from "next";

export default function manifest(): MetadataRoute.Manifest {
  return {
    name: "FIXNA TECH Consulting",
    short_name: "FIXNA TECH",
    description: "Enterprise architecture and technology consulting.",
    start_url: "/",
    display: "standalone",
    background_color: "#f5f7f4",
    theme_color: "#0066ff",
    icons: [
      { src: "/icon.svg", sizes: "any", type: "image/svg+xml", purpose: "any" },
      { src: "/apple-icon.svg", sizes: "any", type: "image/svg+xml" },
    ],
  };
}
