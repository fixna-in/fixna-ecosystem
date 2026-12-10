/** @type {import('next').NextConfig} */
const nextConfig = {
  reactStrictMode: true,
  // Workspace TS packages are consumed as source (exports -> src/*.ts).
  transpilePackages: ["@fixna/auth-client", "@fixna/brand", "@fixna/design-system", "@fixna/product-ui"],
  images: {
    domains: ['localhost'],
  },
};

module.exports = nextConfig;