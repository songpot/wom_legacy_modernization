import type { NextConfig } from "next";

const nextConfig: NextConfig = {
  reactStrictMode: true,
  poweredByHeader: false,
  devIndicators: false,
  agentRules: false,
  experimental: {
    // Keep Next.js from writing generated agent instruction files into the project.
    agentUpgrade: false,
  },
};

export default nextConfig;
