import type { NextConfig } from "next";

const nextConfig: NextConfig = {
  output: 'standalone',
  serverExternalPackages: ['@prisma/client', 'bcryptjs'],
  async rewrites() {
    return [
      {
        // Keep NextAuth routes handled by Next.js route handlers under /api/auth/*
        source: '/api/:path((?!auth(?:/|$)).*)',
        destination: 'http://localhost:8080/api/:path',
      },
    ];
  },
};

export default nextConfig;
