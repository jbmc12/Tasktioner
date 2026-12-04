// Serves the production build like a real host would: gzip, long cache for hashed files,
// and index.html for any unknown path (so /tasks/3/edit works on reload).
// Run after "ng build":  node tools/serve-dist.mjs   → http://localhost:8081
import { createServer } from 'node:http';
import { readFile, stat } from 'node:fs/promises';
import { extname, join, normalize } from 'node:path';
import { fileURLToPath } from 'node:url';
import { gzipSync } from 'node:zlib';

const ROOT = fileURLToPath(new URL('../frontend/dist/frontend/browser/', import.meta.url));
const PORT = Number(process.env.PORT ?? 8081);
const TYPES = {
  '.html': 'text/html; charset=utf-8', '.js': 'text/javascript', '.css': 'text/css', '.json': 'application/json',
  '.webmanifest': 'application/manifest+json', '.svg': 'image/svg+xml', '.png': 'image/png', '.webp': 'image/webp',
  '.ico': 'image/x-icon', '.woff2': 'font/woff2', '.txt': 'text/plain',
};
const COMPRESSIBLE = new Set(['.html', '.js', '.css', '.json', '.webmanifest', '.svg', '.txt']);

createServer(async (req, res) => {
  const path = normalize(decodeURIComponent(new URL(req.url, 'http://x').pathname)).replace(/^(\.\.[/\\])+/, '');
  let file = join(ROOT, path);
  try {
    if (!(await stat(file)).isFile()) throw new Error();
  } catch {
    file = join(ROOT, 'index.html');
  }
  const ext = extname(file);
  let body;
  try {
    body = await readFile(file);
  } catch {
    // No index.html means there is no build yet: explain instead of crashing the server
    res.writeHead(503, { 'Content-Type': 'text/plain; charset=utf-8' })
      .end(`No production build found in ${ROOT}\nRun the "Build production" configuration (ng build) first, then reload.`);
    return;
  }
  const headers = { 'Content-Type': TYPES[ext] ?? 'application/octet-stream' };
  headers['Cache-Control'] = /-[A-Za-z0-9_]{8,}\.(js|css|woff2)$/.test(file) ? 'public, max-age=31536000, immutable' : 'no-cache';
  if (COMPRESSIBLE.has(ext) && /gzip/.test(req.headers['accept-encoding'] ?? '')) {
    body = gzipSync(body);
    headers['Content-Encoding'] = 'gzip';
  }
  res.writeHead(200, headers).end(body);
}).listen(PORT, () => console.log(`Tasktioner build on http://localhost:${PORT}`));