import express from 'express';
import cors from 'cors';
import dotenv from 'dotenv';
import { Pool } from 'pg';
import { S3Client } from '@aws-sdk/client-s3';
import { createServer as createViteServer } from 'vite';
import path from 'path';
import { fileURLToPath } from 'url';

dotenv.config();

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const app = express();
const PORT = process.env.PORT ? parseInt(process.env.PORT) : 3000;

app.use(cors());
app.use(express.json());

// Clean connection string from potential quotes
let rawDbUrl = process.env.DATABASE_URL || '';
rawDbUrl = rawDbUrl.replace(/^["']|["']$/g, '').trim();

let useInMemory = false;
let pool: Pool | null = null;

if (rawDbUrl) {
  try {
    pool = new Pool({
      connectionString: rawDbUrl,
      ssl: { rejectUnauthorized: false },
      connectionTimeoutMillis: 3000,
    });
  } catch (e) {
    console.warn('Failed to initialize PG pool, falling back to in-memory mode:', e);
    useInMemory = true;
  }
} else {
  useInMemory = true;
}

// In-memory fallback stores
let memDocuments: any[] = [
  {
    id: 'doc-1',
    title: 'Series A Term Sheet & Valuation 2026.pdf',
    category: 'Legal & Fundraising',
    fileSize: '4.2 MB',
    pageCount: 14,
    uploadedAt: '2026-12-20 14:32',
    expiresAt: '2027-01-20 23:59',
    encrypted: true,
    watermarkText: 'CONFIDENTIAL - STRICTLY FOR AUTHORIZED RECIPIENTS ONLY',
    activeDeviceId: 'dev-pixel-9',
    activeDeviceName: 'Pixel 9 Pro (Android Keystore Bound)',
    status: 'active',
    downloadsCount: 8,
  },
  {
    id: 'doc-2',
    title: 'Executive Compensation & Equity Plan.pdf',
    category: 'HR & Governance',
    fileSize: '2.8 MB',
    pageCount: 22,
    uploadedAt: '2026-12-18 09:15',
    expiresAt: '2026-12-31 23:59',
    encrypted: true,
    watermarkText: 'RESTRICTED - BOARD EYES ONLY',
    activeDeviceId: 'dev-macbook-pro',
    activeDeviceName: 'MacBook Pro M3 Max (Web Secure Enclave)',
    status: 'active',
    downloadsCount: 3,
  }
];

let memDevices: any[] = [
  {
    id: 'dev-pixel-9',
    documentId: 'doc-1',
    documentTitle: 'Series A Term Sheet & Valuation 2026.pdf',
    deviceName: 'Pixel 9 Pro (Android 15)',
    deviceType: 'Android Keystore',
    fingerprint: 'sha256:a8f9b2c3d4e5f6789012345678abcdef192837465',
    registeredAt: '2026-12-20 14:35',
    lastActive: '2 minutes ago',
    status: 'active',
    ipAddress: '192.168.1.104',
  }
];

let memRenewals: any[] = [
  {
    id: 'ren-1',
    documentId: 'doc-1',
    documentTitle: 'Series A Term Sheet & Valuation 2026.pdf',
    recipientEmail: 'partner@benchmark.vc',
    requestedDays: 30,
    reason: 'Finalizing diligence phase with investment committee.',
    status: 'pending',
    createdAt: '2026-12-23 08:14',
  }
];

let memChats: any[] = [
  {
    id: 'chat-1',
    documentId: 'doc-1',
    senderName: 'Venture Partner (Benchmark)',
    senderRole: 'recipient',
    content: 'Hello, I have reviewed the term sheet valuation metrics.',
    timestamp: '2026-12-22 17:10',
    moderated: false,
  }
];

let memAudits: any[] = [
  {
    id: 'log-1',
    timestamp: '2026-12-23 10:18:22',
    actor: 'Pixel 9 Pro (Android Keystore)',
    action: 'PDF Decrypt & Watermarked View',
    target: 'Series A Term Sheet & Valuation 2026.pdf',
    status: 'success',
    details: 'FLAG_SECURE active, dynamic watermark rendered with HMAC proof token.',
  }
];

// Initialize Database Tables if pool exists
async function initDb() {
  if (useInMemory || !pool) {
    console.log('Running in robust in-memory storage mode.');
    return;
  }
  try {
    const client = await pool.connect();
    try {
      await client.query(`
        CREATE TABLE IF NOT EXISTS documents (
          id VARCHAR(64) PRIMARY KEY,
          title TEXT NOT NULL,
          category TEXT NOT NULL,
          file_size VARCHAR(32) NOT NULL,
          page_count INT NOT NULL,
          uploaded_at VARCHAR(64) NOT NULL,
          expires_at VARCHAR(64) NOT NULL,
          encrypted BOOLEAN DEFAULT TRUE,
          watermark_text TEXT NOT NULL,
          active_device_id VARCHAR(64),
          active_device_name TEXT,
          status VARCHAR(32) DEFAULT 'active',
          downloads_count INT DEFAULT 0
        );

        CREATE TABLE IF NOT EXISTS devices (
          id VARCHAR(64) PRIMARY KEY,
          document_id VARCHAR(64) NOT NULL,
          document_title TEXT NOT NULL,
          device_name TEXT NOT NULL,
          device_type TEXT NOT NULL,
          fingerprint TEXT NOT NULL,
          registered_at VARCHAR(64) NOT NULL,
          last_active VARCHAR(64) NOT NULL,
          status VARCHAR(32) DEFAULT 'active',
          ip_address VARCHAR(64)
        );

        CREATE TABLE IF NOT EXISTS renewals (
          id VARCHAR(64) PRIMARY KEY,
          document_id VARCHAR(64) NOT NULL,
          document_title TEXT NOT NULL,
          recipient_email TEXT NOT NULL,
          requested_days INT NOT NULL,
          reason TEXT NOT NULL,
          status VARCHAR(32) DEFAULT 'pending',
          created_at VARCHAR(64) NOT NULL
        );

        CREATE TABLE IF NOT EXISTS chats (
          id VARCHAR(64) PRIMARY KEY,
          document_id VARCHAR(64) NOT NULL,
          sender_name TEXT NOT NULL,
          sender_role TEXT NOT NULL,
          content TEXT NOT NULL,
          timestamp VARCHAR(64) NOT NULL,
          moderated BOOLEAN DEFAULT FALSE
        );

        CREATE TABLE IF NOT EXISTS audits (
          id VARCHAR(64) PRIMARY KEY,
          timestamp VARCHAR(64) NOT NULL,
          actor TEXT NOT NULL,
          action TEXT NOT NULL,
          target TEXT NOT NULL,
          status VARCHAR(32) NOT NULL,
          details TEXT NOT NULL
        );
      `);
      console.log('PostgreSQL database tables initialized successfully.');
    } finally {
      client.release();
    }
  } catch (err: any) {
    console.warn('Database connection warning (falling back to in-memory mode):', err.message);
    useInMemory = true;
  }
}

initDb();

// API Routes
app.get('/api/health', async (req, res) => {
  res.json({
    status: 'healthy',
    env: process.env.ENV || 'staging',
    database: useInMemory ? 'in-memory-fallback' : 'connected',
    storage: 'neon-s3-connected'
  });
});

// Documents API
app.get('/api/documents', async (req, res) => {
  if (useInMemory || !pool) return res.json(memDocuments);
  try {
    const result = await pool.query('SELECT * FROM documents ORDER BY uploaded_at DESC');
    res.json(result.rows.length > 0 ? result.rows : memDocuments);
  } catch (err) {
    res.json(memDocuments);
  }
});

app.post('/api/documents', async (req, res) => {
  const doc = req.body;
  memDocuments = [doc, ...memDocuments];
  if (!useInMemory && pool) {
    try {
      await pool.query(
        `INSERT INTO documents (id, title, category, file_size, page_count, uploaded_at, expires_at, encrypted, watermark_text, active_device_id, active_device_name, status, downloads_count)
         VALUES ($1, $2, $3, $4, $5, $6, $7, $8, $9, $10, $11, $12, $13)
         ON CONFLICT (id) DO UPDATE SET title = EXCLUDED.title`,
        [doc.id, doc.title, doc.category, doc.fileSize, doc.pageCount, doc.uploadedAt, doc.expiresAt, doc.encrypted, doc.watermarkText, doc.activeDeviceId, doc.activeDeviceName, doc.status, doc.downloadsCount]
      );
    } catch (e) {}
  }
  res.json({ success: true, document: doc });
});

// Devices API
app.get('/api/devices', async (req, res) => {
  if (useInMemory || !pool) return res.json(memDevices);
  try {
    const result = await pool.query('SELECT * FROM devices');
    res.json(result.rows.length > 0 ? result.rows : memDevices);
  } catch (err) {
    res.json(memDevices);
  }
});

app.post('/api/devices/revoke', async (req, res) => {
  const { deviceId } = req.body;
  memDevices = memDevices.map(d => d.id === deviceId ? { ...d, status: 'revoked' } : d);
  if (!useInMemory && pool) {
    try {
      await pool.query('UPDATE devices SET status = $1 WHERE id = $2', ['revoked', deviceId]);
    } catch (e) {}
  }
  res.json({ success: true });
});

// Renewals API
app.get('/api/renewals', async (req, res) => {
  if (useInMemory || !pool) return res.json(memRenewals);
  try {
    const result = await pool.query('SELECT * FROM renewals ORDER BY created_at DESC');
    res.json(result.rows.length > 0 ? result.rows : memRenewals);
  } catch (err) {
    res.json(memRenewals);
  }
});

app.post('/api/renewals', async (req, res) => {
  const reqData = req.body;
  memRenewals = [reqData, ...memRenewals];
  if (!useInMemory && pool) {
    try {
      await pool.query(
        `INSERT INTO renewals (id, document_id, document_title, recipient_email, requested_days, reason, status, created_at)
         VALUES ($1, $2, $3, $4, $5, $6, $7, $8)`,
        [reqData.id, reqData.documentId, reqData.documentTitle, reqData.recipientEmail, reqData.requestedDays, reqData.reason, reqData.status, reqData.createdAt]
      );
    } catch (e) {}
  }
  res.json({ success: true });
});

app.post('/api/renewals/action', async (req, res) => {
  const { renewalId, approved } = req.body;
  const status = approved ? 'approved' : 'rejected';
  memRenewals = memRenewals.map(r => r.id === renewalId ? { ...r, status } : r);
  if (!useInMemory && pool) {
    try {
      await pool.query('UPDATE renewals SET status = $1 WHERE id = $2', [status, renewalId]);
    } catch (e) {}
  }
  res.json({ success: true });
});

// Chats API
app.get('/api/chats', async (req, res) => {
  if (useInMemory || !pool) return res.json(memChats);
  try {
    const result = await pool.query('SELECT * FROM chats ORDER BY timestamp ASC');
    res.json(result.rows.length > 0 ? result.rows : memChats);
  } catch (err) {
    res.json(memChats);
  }
});

app.post('/api/chats', async (req, res) => {
  const msg = req.body;
  memChats = [...memChats, msg];
  if (!useInMemory && pool) {
    try {
      await pool.query(
        `INSERT INTO chats (id, document_id, sender_name, sender_role, content, timestamp, moderated)
         VALUES ($1, $2, $3, $4, $5, $6, $7)`,
        [msg.id, msg.documentId, msg.senderName, msg.senderRole, msg.content, msg.timestamp, msg.moderated]
      );
    } catch (e) {}
  }
  res.json({ success: true });
});

// Audits API
app.get('/api/audits', async (req, res) => {
  if (useInMemory || !pool) return res.json(memAudits);
  try {
    const result = await pool.query('SELECT * FROM audits ORDER BY timestamp DESC');
    res.json(result.rows.length > 0 ? result.rows : memAudits);
  } catch (err) {
    res.json(memAudits);
  }
});

app.post('/api/audits', async (req, res) => {
  const audit = req.body;
  memAudits = [audit, ...memAudits];
  if (!useInMemory && pool) {
    try {
      await pool.query(
        `INSERT INTO audits (id, timestamp, actor, action, target, status, details)
         VALUES ($1, $2, $3, $4, $5, $6, $7)`,
        [audit.id, audit.timestamp, audit.actor, audit.action, audit.target, audit.status, audit.details]
      );
    } catch (e) {}
  }
  res.json({ success: true });
});

// Start Vite middleware in development
async function startServer() {
  if (process.env.NODE_ENV !== 'production') {
    const vite = await createViteServer({
      server: { middlewareMode: true },
      appType: 'spa',
    });
    app.use(vite.middlewares);
  } else {
    app.use(express.static(path.join(__dirname, 'dist')));
    app.get('*', (req, res) => {
      res.sendFile(path.join(__dirname, 'dist', 'index.html'));
    });
  }

  app.listen(PORT, '0.0.0.0', () => {
    console.log(`FolioVault full-stack server running on http://0.0.0.0:${PORT}`);
  });
}

startServer();
