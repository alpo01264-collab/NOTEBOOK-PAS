import http from 'node:http';
import os from 'node:os';
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const root = path.join(path.dirname(fileURLToPath(import.meta.url)), 'dist');
const port = Number(process.env.PORT || 4173);
let vault = null;
const address = Object.values(os.networkInterfaces()).flat().find(i => i && i.family === 'IPv4' && !i.internal)?.address || '127.0.0.1';
const mime = {'.html':'text/html; charset=utf-8','.js':'text/javascript; charset=utf-8','.css':'text/css; charset=utf-8','.svg':'image/svg+xml','.png':'image/png'};
http.createServer((req,res) => {
  res.setHeader('Cache-Control','no-store');
  if (req.url === '/api/info' && req.method === 'GET') { res.setHeader('Content-Type','application/json'); return res.end(JSON.stringify({address,port,hasVault:!!vault})); }
  if (req.url === '/api/vault' && req.method === 'GET') { res.setHeader('Content-Type','application/json'); return res.end(JSON.stringify(vault)); }
  if (req.url === '/api/vault' && req.method === 'PUT') {
    let body=''; req.on('data', chunk => { body += chunk; if(body.length > 1024*1024) req.destroy(); });
    return req.on('end', () => { try { const data=JSON.parse(body); if (!data || data.version !== 1 || typeof data.ciphertext !== 'string' || typeof data.nonce !== 'string' || typeof data.salt !== 'string') throw Error(); vault=data; res.writeHead(204).end(); } catch { res.writeHead(400).end(); } });
  }
  if(req.method !== 'GET') return res.writeHead(405).end();
  const pathname = decodeURIComponent(new URL(req.url,'http://localhost').pathname);
  const file = path.resolve(root, '.' + (pathname === '/' ? '/index.html' : pathname));
  if (!file.startsWith(root + path.sep)) return res.writeHead(403).end();
  fs.readFile(file,(err,data)=> { if(err) return res.writeHead(404).end('Not found. Run npm run build first.'); res.setHeader('Content-Type',mime[path.extname(file)] || 'application/octet-stream'); res.end(data); });
}).listen(port,'0.0.0.0',()=>console.log(`Notebook PAS: http://localhost:${port}\nPhone on same Wi-Fi: http://${address}:${port}\nKeep this window open.`));
