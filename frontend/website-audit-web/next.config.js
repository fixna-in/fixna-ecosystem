/** @type {import('next').NextConfig} */
const nextConfig = {
  reactStrictMode: true,
  // Workspace TS packages are consumed as source (exports -> src/*.ts).
  transpilePackages: ["@fixna/auth-client", "@fixna/brand", "@fixna/design-system"],
};

module.exports = nextConfig;
