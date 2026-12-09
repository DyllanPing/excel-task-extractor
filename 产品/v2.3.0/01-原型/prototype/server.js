﻿const http = require('http');
const fs = require('fs');
const path = require('path');

const PORT = 8000;
const HOST = '0.0.0.0';
const root = __dirname;

const mimeTypes = {
    '.html': 'text/html; charset=utf-8',
    '.css': 'text/css; charset=utf-8',
    '.js': 'application/javascript; charset=utf-8',
    '.json': 'application/json; charset=utf-8',
    '.png': 'image/png',
    '.jpg': 'image/jpeg',
    '.jpeg': 'image/jpeg',
    '.gif': 'image/gif',
    '.svg': 'image/svg+xml',
    '.ico': 'image/x-icon',
    '.txt': 'text/plain; charset=utf-8'
};

function getLocalIP() {
    const os = require('os');
    const interfaces = os.networkInterfaces();
    for (const name of Object.keys(interfaces)) {
        for (const iface of interfaces[name]) {
            if (iface.family === 'IPv4' && !iface.internal && !iface.address.startsWith('169.254')) {
                return iface.address;
            }
        }
    }
    return '127.0.0.1';
}

const server = http.createServer((req, res) => {
    const parsedUrl = new URL(req.url, `http://${req.headers.host}`);
    let filePath = parsedUrl.pathname === '/' ? '/pc/report-overview.html' : parsedUrl.pathname;
    filePath = decodeURIComponent(filePath);
    
    if (filePath.includes('..')) {
        res.writeHead(403);
        res.end('Forbidden');
        return;
    }

    const fullPath = path.join(root, filePath);
    
    fs.readFile(fullPath, (err, content) => {
        if (err) {
            res.writeHead(404);
            res.end(`404 Not Found: ${filePath}`);
        } else {
            const ext = path.extname(fullPath).toLowerCase();
            const contentType = mimeTypes[ext] || 'application/octet-stream';
            res.writeHead(200, { 'Content-Type': contentType });
            res.end(content);
        }
    });
});

server.listen(PORT, HOST, () => {
    const localIP = getLocalIP();
    console.log('===========================================');
    console.log('         AI商企视界 2.0.0 原型服务已启动');
    console.log('===========================================');
    console.log(`  本地访问: http://localhost:${PORT}`);
    console.log(`  IP访问:   http://${localIP}:${PORT}`);
    console.log('===========================================');
    console.log('  按 Ctrl+C 停止服务');
    console.log('===========================================');
});
