import path from "node:path";
import { fileURLToPath } from "node:url";

const rootDirectory = path.join(path.dirname(fileURLToPath(import.meta.url)), "..", "..");

/** @type {import('next').NextConfig} */
const nextConfig = {
  reactStrictMode: true,
  output: "standalone",
  outputFileTracingRoot: rootDirectory,
  // Workspace TS packages are consumed as source (exports -> src/*.ts).
  transpilePackages: ["@fixna/auth-client", "@fixna/brand", "@fixna/design-system"],
};

export default nextConfig;
