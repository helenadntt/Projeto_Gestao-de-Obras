import path from "path";
import { fileURLToPath } from "url";
import type { NextConfig } from "next";

const currentDir = path.dirname(fileURLToPath(import.meta.url));

const nextConfig: NextConfig = {
  output: "standalone",
  outputFileTracingRoot: currentDir,
};

export default nextConfig;
