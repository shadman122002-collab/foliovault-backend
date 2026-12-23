import React, { useState } from 'react';
import {
  FileText,
  Upload,
  Shield,
  Smartphone,
  MessageSquare,
  Activity,
  CheckCircle2,
  XCircle,
  Clock,
  Trash2,
  Eye,
  Lock,
  Send,
  AlertTriangle,
  Check,
  Plus,
  Server,
  Key,
  Filter
} from 'lucide-react';
import { DocumentItem, DeviceBinding, RenewalRequest, ChatMessage, AuditLog } from '../types';

interface OwnerDashboardProps {
  documents: DocumentItem[];
  devices: DeviceBinding[];
  renewalRequests: RenewalRequest[];
  chatMessages: ChatMessage[];
  auditLogs: AuditLog[];
  onOpenReader: (doc: DocumentItem) => void;
  onUploadDocument: (newDoc: DocumentItem) => void;
  onRevokeDevice: (deviceId: string) => void;
  onHandleRenewal: (renewalId: string, approved: boolean) => void;
  onSendChatMessage: (documentId: string, content: string) => void;
}

export const OwnerDashboard: React.FC<OwnerDashboardProps> = ({
  documents,
  devices,
  renewalRequests,
  chatMessages,
  auditLogs,
  onOpenReader,
  onUploadDocument,
  onRevokeDevice,
  onHandleRenewal,
  onSendChatMessage,
}) => {
  const [activeTab, setActiveTab] = useState<'documents' | 'devices' | 'renewals' | 'chat' | 'audit'>('documents');
  const [isUploadModalOpen, setIsUploadModalOpen] = useState(false);
  const [selectedChatDocId, setSelectedChatDocId] = useState(documents[0]?.id || 'doc-1');
  const [replyContent, setReplyContent] = useState('');

  // Upload Form State
  const [newTitle, setNewTitle] = useState('');
  const [newCategory, setNewCategory] = useState('Legal & Fundraising');
  const [newWatermark, setNewWatermark] = useState('CONFIDENTIAL - OWNER EYES ONLY');
  const [newExpiresInDays, setNewExpiresInDays] = useState('30');

  const handleCreateDocument = (e: React.FormEvent) => {
    e.preventDefault();
    if (!newTitle) return;

    const doc: DocumentItem = {
      id: `doc-${Date.now()}`,
      title: newTitle.endsWith('.pdf') ? newTitle : `${newTitle}.pdf`,
      category: newCategory,
      fileSize: `${(Math.random() * 5 + 1.5).toFixed(1)} MB`,
      pageCount: Math.floor(Math.random() * 30) + 10,
      uploadedAt: new Date().toISOString().replace('T', ' ').substring(0, 16),
      expiresAt: new Date(Date.now() + parseInt(newExpiresInDays) * 86400000).toISOString().replace('T', ' ').substring(0, 16),
      encrypted: true,
      watermarkText: newWatermark,
      activeDeviceId: null,
      activeDeviceName: null,
      status: 'active',
      downloadsCount: 0,
    };

    onUploadDocument(doc);
    setNewTitle('');
    setIsUploadModalOpen(false);
  };

  const handleSendChat = (e: React.FormEvent) => {
    e.preventDefault();
    if (!replyContent.trim()) return;
    onSendChatMessage(selectedChatDocId, replyContent);
    setReplyContent('');
  };

  const pendingRenewalsCount = renewalRequests.filter((r) => r.status === 'pending').length;

  return (
    <div className="max-w-7xl mx-auto px-4 lg:px-8 py-8 space-y-8">
      {/* Welcome Banner */}
      <div className="relative overflow-hidden rounded-3xl bg-gradient-to-r from-indigo-900/60 via-slate-900 to-purple-900/60 border border-slate-800 p-8 shadow-2xl">
        <div className="absolute top-0 right-0 p-8 opacity-10 pointer-events-none">
          <Shield className="w-64 h-64 text-indigo-400" />
        </div>
        <div className="relative z-10 max-w-2xl">
          <div className="inline-flex items-center gap-2 px-3 py-1 rounded-full bg-indigo-500/10 border border-indigo-500/20 text-indigo-400 text-xs font-mono mb-4">
            <Key className="w-3.5 h-3.5" />
            Owner Portal & Security Command
          </div>
          <h2 className="text-2xl sm:text-3xl font-extrabold text-white tracking-tight mb-2">
            Secure Document & Vault Management
          </h2>
          <p className="text-sm text-slate-300 leading-relaxed">
            Monitor encrypted PDF access, enforce Android Keystore device binding, review renewal requests, and moderate secure communications.
          </p>
        </div>
      </div>

      {/* Navigation Tabs */}
      <div className="flex items-center gap-2 border-b border-slate-800 overflow-x-auto pb-px">
        <button
          onClick={() => setActiveTab('documents')}
          className={`flex items-center gap-2 px-5 py-3 border-b-2 text-xs font-bold transition whitespace-nowrap ${
            activeTab === 'documents'
              ? 'border-indigo-500 text-indigo-400 bg-indigo-500/5'
              : 'border-transparent text-slate-400 hover:text-slate-200'
          }`}
        >
          <FileText className="w-4 h-4" />
          Protected Documents ({documents.length})
        </button>
        <button
          onClick={() => setActiveTab('devices')}
          className={`flex items-center gap-2 px-5 py-3 border-b-2 text-xs font-bold transition whitespace-nowrap ${
            activeTab === 'devices'
              ? 'border-indigo-500 text-indigo-400 bg-indigo-500/5'
              : 'border-transparent text-slate-400 hover:text-slate-200'
          }`}
        >
          <Smartphone className="w-4 h-4" />
          Bound Devices ({devices.length})
        </button>
        <button
          onClick={() => setActiveTab('renewals')}
          className={`flex items-center gap-2 px-5 py-3 border-b-2 text-xs font-bold transition whitespace-nowrap ${
            activeTab === 'renewals'
              ? 'border-indigo-500 text-indigo-400 bg-indigo-500/5'
              : 'border-transparent text-slate-400 hover:text-slate-200'
          }`}
        >
          <Clock className="w-4 h-4" />
          Renewal Requests
          {pendingRenewalsCount > 0 && (
            <span className="px-2 py-0.5 rounded-full bg-rose-500 text-white text-[10px] font-mono">
              {pendingRenewalsCount}
            </span>
          )}
        </button>
        <button
          onClick={() => setActiveTab('chat')}
          className={`flex items-center gap-2 px-5 py-3 border-b-2 text-xs font-bold transition whitespace-nowrap ${
            activeTab === 'chat'
              ? 'border-indigo-500 text-indigo-400 bg-indigo-500/5'
              : 'border-transparent text-slate-400 hover:text-slate-200'
          }`}
        >
          <MessageSquare className="w-4 h-4" />
          Secure Chat & Moderation
        </button>
        <button
          onClick={() => setActiveTab('audit')}
          className={`flex items-center gap-2 px-5 py-3 border-b-2 text-xs font-bold transition whitespace-nowrap ${
            activeTab === 'audit'
              ? 'border-indigo-500 text-indigo-400 bg-indigo-500/5'
              : 'border-transparent text-slate-400 hover:text-slate-200'
          }`}
        >
          <Activity className="w-4 h-4" />
          Audit Logs
        </button>
      </div>

      {/* Tab 1: Documents */}
      {activeTab === 'documents' && (
        <div className="space-y-6">
          <div className="flex flex-col sm:flex-row items-start sm:items-center justify-between gap-4">
            <div>
              <h3 className="text-lg font-bold text-white">Encrypted PDF Vault</h3>
              <p className="text-xs text-slate-400">Upload and manage PDFs with FastAPI preparation worker and dynamic watermarking.</p>
            </div>
            <button
              onClick={() => setIsUploadModalOpen(true)}
              className="flex items-center gap-2 px-4 py-2.5 rounded-xl bg-indigo-600 hover:bg-indigo-500 text-white text-xs font-semibold shadow-lg shadow-indigo-600/30 transition"
            >
              <Plus className="w-4 h-4" />
              Upload & Protect PDF
            </button>
          </div>

          <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
            {documents.map((doc) => (
              <div
                key={doc.id}
                className="bg-slate-900 border border-slate-800 rounded-2xl p-6 shadow-xl flex flex-col justify-between hover:border-slate-700 transition"
              >
                <div className="space-y-3">
                  <div className="flex items-start justify-between gap-3">
                    <div className="flex items-center gap-3">
                      <div className="w-10 h-10 rounded-xl bg-indigo-500/10 border border-indigo-500/20 flex items-center justify-center text-indigo-400 shrink-0">
                        <FileText className="w-5 h-5" />
                      </div>
                      <div>
                        <h4 className="text-sm font-bold text-white hover:text-indigo-400 transition cursor-pointer">
                          {doc.title}
                        </h4>
                        <span className="text-[11px] font-mono text-indigo-400 bg-indigo-500/10 px-2 py-0.5 rounded-md border border-indigo-500/20">
                          {doc.category}
                        </span>
                      </div>
                    </div>
                    <span className="px-2.5 py-1 rounded-full bg-emerald-500/10 border border-emerald-500/20 text-emerald-400 text-[11px] font-mono font-medium">
                      Encrypted
                    </span>
                  </div>

                  <div className="grid grid-cols-3 gap-2 py-2 border-y border-slate-800/80 text-[11px] text-slate-400 font-mono">
                    <div>
                      <span className="block text-slate-500">Size</span>
                      {doc.fileSize} ({doc.pageCount} pages)
                    </div>
                    <div>
                      <span className="block text-slate-500">Expires</span>
                      {doc.expiresAt.substring(0, 10)}
                    </div>
                    <div>
                      <span className="block text-slate-500">Views</span>
                      {doc.downloadsCount} times
                    </div>
                  </div>

                  <div className="text-xs text-slate-300">
                    <span className="text-slate-500 block text-[10px] font-mono mb-0.5">ACTIVE DEVICE BINDING</span>
                    {doc.activeDeviceName ? (
                      <span className="text-emerald-400 font-medium flex items-center gap-1.5">
                        <Smartphone className="w-3.5 h-3.5" />
                        {doc.activeDeviceName}
                      </span>
                    ) : (
                      <span className="text-amber-400 font-medium">No active device bound (Ready for reader enrollment)</span>
                    )}
                  </div>
                </div>

                <div className="pt-4 mt-4 border-t border-slate-800 flex items-center justify-between gap-3">
                  <span className="text-[11px] text-slate-500 font-mono">ID: {doc.id}</span>
                  <button
                    onClick={() => onOpenReader(doc)}
                    className="flex items-center gap-1.5 px-3.5 py-1.5 rounded-lg bg-slate-800 hover:bg-slate-700 text-slate-200 text-xs font-semibold transition"
                  >
                    <Eye className="w-3.5 h-3.5 text-indigo-400" />
                    Secure View
                  </button>
                </div>
              </div>
            ))}
          </div>
        </div>
      )}

      {/* Tab 2: Devices */}
      {activeTab === 'devices' && (
        <div className="space-y-6">
          <div>
            <h3 className="text-lg font-bold text-white">Bound Devices & Cryptographic Keys</h3>
            <p className="text-xs text-slate-400">Manage Android Keystore and Web Enclave device fingerprints enforcing single active device security.</p>
          </div>

          <div className="bg-slate-900 border border-slate-800 rounded-2xl overflow-hidden shadow-xl">
            <div className="overflow-x-auto">
              <table className="w-full text-left border-collapse text-xs">
                <thead>
                  <tr className="border-b border-slate-800 bg-slate-950/60 text-slate-400 font-mono">
                    <th className="p-4">Device Name & Type</th>
                    <th className="p-4">Associated Document</th>
                    <th className="p-4">Cryptographic Fingerprint</th>
                    <th className="p-4">Last Active</th>
                    <th className="p-4">Status</th>
                    <th className="p-4 text-right">Actions</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-800">
                  {devices.map((dev) => (
                    <tr key={dev.id} className="hover:bg-slate-800/40 transition">
                      <td className="p-4">
                        <div className="font-bold text-white flex items-center gap-2">
                          <Smartphone className="w-4 h-4 text-indigo-400" />
                          {dev.deviceName}
                        </div>
                        <span className="text-[11px] text-slate-400 font-mono">{dev.deviceType}</span>
                      </td>
                      <td className="p-4 font-medium text-slate-300">{dev.documentTitle}</td>
                      <td className="p-4 font-mono text-[11px] text-slate-400 truncate max-w-[180px]">
                        {dev.fingerprint}
                      </td>
                      <td className="p-4 text-slate-300 font-mono text-[11px]">{dev.lastActive}</td>
                      <td className="p-4">
                        <span
                          className={`px-2.5 py-1 rounded-full text-[10px] font-mono font-semibold ${
                            dev.status === 'active'
                              ? 'bg-emerald-500/10 text-emerald-400 border border-emerald-500/20'
                              : 'bg-rose-500/10 text-rose-400 border border-rose-500/20'
                          }`}
                        >
                          {dev.status.toUpperCase()}
                        </span>
                      </td>
                      <td className="p-4 text-right">
                        {dev.status === 'active' && (
                          <button
                            onClick={() => onRevokeDevice(dev.id)}
                            className="px-3 py-1 rounded-lg bg-rose-500/10 hover:bg-rose-500/20 text-rose-400 text-xs font-semibold border border-rose-500/30 transition"
                          >
                            Revoke Binding
                          </button>
                        )}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>
        </div>
      )}

      {/* Tab 3: Renewals */}
      {activeTab === 'renewals' && (
        <div className="space-y-6">
          <div>
            <h3 className="text-lg font-bold text-white">Document Access Renewal Requests</h3>
            <p className="text-xs text-slate-400">Review and approve extension requests from authorized recipients.</p>
          </div>

          <div className="grid grid-cols-1 gap-4">
            {renewalRequests.map((req) => (
              <div
                key={req.id}
                className="bg-slate-900 border border-slate-800 rounded-2xl p-6 shadow-xl flex flex-col md:flex-row items-start md:items-center justify-between gap-6"
              >
                <div className="space-y-2 max-w-2xl">
                  <div className="flex items-center gap-3">
                    <span className="font-mono text-xs text-indigo-400">{req.recipientEmail}</span>
                    <span className="text-slate-500">•</span>
                    <span className="text-xs text-slate-400">{req.createdAt}</span>
                  </div>
                  <h4 className="text-base font-bold text-white">{req.documentTitle}</h4>
                  <p className="text-xs text-slate-300 bg-slate-950 p-3 rounded-xl border border-slate-800">
                    <strong className="text-indigo-400 font-medium">Reason ({req.requestedDays} days requested):</strong> "{req.reason}"
                  </p>
                </div>

                <div className="flex items-center gap-3 shrink-0">
                  {req.status === 'pending' ? (
                    <>
                      <button
                        onClick={() => onHandleRenewal(req.id, false)}
                        className="flex items-center gap-1.5 px-4 py-2 rounded-xl bg-rose-500/10 hover:bg-rose-500/20 border border-rose-500/30 text-rose-400 text-xs font-semibold transition"
                      >
                        <XCircle className="w-4 h-4" />
                        Reject
                      </button>
                      <button
                        onClick={() => onHandleRenewal(req.id, true)}
                        className="flex items-center gap-1.5 px-4 py-2 rounded-xl bg-emerald-600 hover:bg-emerald-500 text-white text-xs font-semibold shadow-lg shadow-emerald-600/30 transition"
                      >
                        <CheckCircle2 className="w-4 h-4" />
                        Approve Extension
                      </button>
                    </>
                  ) : (
                    <span
                      className={`px-3 py-1.5 rounded-xl text-xs font-mono font-semibold ${
                        req.status === 'approved'
                          ? 'bg-emerald-500/10 text-emerald-400 border border-emerald-500/20'
                          : 'bg-rose-500/10 text-rose-400 border border-rose-500/20'
                      }`}
                    >
                      {req.status.toUpperCase()}
                    </span>
                  )}
                </div>
              </div>
            ))}
          </div>
        </div>
      )}

      {/* Tab 4: Chat & Moderation */}
      {activeTab === 'chat' && (
        <div className="space-y-6">
          <div>
            <h3 className="text-lg font-bold text-white">Secure Encrypted Chat & Moderation</h3>
            <p className="text-xs text-slate-400">Direct encrypted channel with protected document recipients.</p>
          </div>

          <div className="grid grid-cols-1 lg:grid-cols-3 gap-6 bg-slate-900 border border-slate-800 rounded-3xl overflow-hidden shadow-2xl h-[600px]">
            {/* Document Selector Sidebar */}
            <div className="border-r border-slate-800 p-4 space-y-3 bg-slate-950/40">
              <span className="text-xs font-mono text-slate-400 block px-2">SELECT DOCUMENT CHANNEL</span>
              <div className="space-y-2">
                {documents.map((doc) => (
                  <button
                    key={doc.id}
                    onClick={() => setSelectedChatDocId(doc.id)}
                    className={`w-full text-left p-3 rounded-xl transition flex flex-col gap-1 ${
                      selectedChatDocId === doc.id
                        ? 'bg-indigo-600/20 border border-indigo-500/40 text-white'
                        : 'hover:bg-slate-800/50 text-slate-300 border border-transparent'
                    }`}
                  >
                    <span className="text-xs font-bold truncate">{doc.title}</span>
                    <span className="text-[10px] text-slate-400 font-mono">{doc.category}</span>
                  </button>
                ))}
              </div>
            </div>

            {/* Chat Conversation Area */}
            <div className="lg:col-span-2 flex flex-col justify-between bg-slate-900/60">
              {/* Messages list */}
              <div className="flex-1 p-6 overflow-y-auto space-y-4">
                {chatMessages
                  .filter((m) => m.documentId === selectedChatDocId)
                  .map((msg) => (
                    <div
                      key={msg.id}
                      className={`flex flex-col ${msg.senderRole === 'owner' ? 'items-end' : 'items-start'}`}
                    >
                      <div className="flex items-center gap-2 mb-1 px-1">
                        <span className="text-[11px] font-bold text-slate-300">{msg.senderName}</span>
                        <span className="text-[10px] text-slate-500 font-mono">{msg.timestamp}</span>
                      </div>
                      <div
                        className={`max-w-md p-4 rounded-2xl text-xs leading-relaxed ${
                          msg.senderRole === 'owner'
                            ? 'bg-indigo-600 text-white rounded-br-sm shadow-lg shadow-indigo-600/20'
                            : 'bg-slate-800 text-slate-100 rounded-bl-sm border border-slate-700'
                        }`}
                      >
                        {msg.content}
                      </div>
                    </div>
                  ))}
              </div>

              {/* Chat Input */}
              <form onSubmit={handleSendChat} className="p-4 border-t border-slate-800 bg-slate-950 flex items-center gap-3">
                <input
                  type="text"
                  value={replyContent}
                  onChange={(e) => setReplyContent(e.target.value)}
                  placeholder="Type secure reply to recipient..."
                  className="flex-1 bg-slate-900 border border-slate-800 rounded-xl px-4 py-3 text-xs text-slate-100 focus:outline-none focus:ring-2 focus:ring-indigo-500 transition"
                />
                <button
                  type="submit"
                  className="flex items-center gap-2 px-5 py-3 rounded-xl bg-indigo-600 hover:bg-indigo-500 text-white text-xs font-semibold shadow-lg shadow-indigo-600/30 transition"
                >
                  <Send className="w-4 h-4" />
                  Send
                </button>
              </form>
            </div>
          </div>
        </div>
      )}

      {/* Tab 5: Audit Logs */}
      {activeTab === 'audit' && (
        <div className="space-y-6">
          <div>
            <h3 className="text-lg font-bold text-white">Security & Access Audit Trail</h3>
            <p className="text-xs text-slate-400">Real-time log of decryption challenges, watermarked views, and security policy checks.</p>
          </div>

          <div className="bg-slate-900 border border-slate-800 rounded-2xl overflow-hidden shadow-xl">
            <div className="overflow-x-auto">
              <table className="w-full text-left border-collapse text-xs">
                <thead>
                  <tr className="border-b border-slate-800 bg-slate-950/60 text-slate-400 font-mono">
                    <th className="p-4">Timestamp</th>
                    <th className="p-4">Actor</th>
                    <th className="p-4">Action</th>
                    <th className="p-4">Target Document</th>
                    <th className="p-4">Status</th>
                    <th className="p-4">Details</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-800">
                  {auditLogs.map((log) => (
                    <tr key={log.id} className="hover:bg-slate-800/40 transition">
                      <td className="p-4 font-mono text-[11px] text-slate-400">{log.timestamp}</td>
                      <td className="p-4 font-bold text-slate-200">{log.actor}</td>
                      <td className="p-4 text-indigo-400 font-medium">{log.action}</td>
                      <td className="p-4 text-slate-300">{log.target}</td>
                      <td className="p-4">
                        <span
                          className={`px-2.5 py-1 rounded-full text-[10px] font-mono font-semibold ${
                            log.status === 'success'
                              ? 'bg-emerald-500/10 text-emerald-400 border border-emerald-500/20'
                              : log.status === 'warning'
                              ? 'bg-amber-500/10 text-amber-400 border border-amber-500/20'
                              : 'bg-rose-500/10 text-rose-400 border border-rose-500/20'
                          }`}
                        >
                          {log.status.toUpperCase()}
                        </span>
                      </td>
                      <td className="p-4 text-slate-400 text-[11px] max-w-xs truncate">{log.details}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>
        </div>
      )}

      {/* Upload Modal */}
      {isUploadModalOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-950/80 backdrop-blur-md animate-fadeIn">
          <div className="w-full max-w-lg bg-slate-900 border border-slate-800 rounded-3xl shadow-2xl p-6 space-y-6">
            <div className="flex items-center justify-between border-b border-slate-800 pb-4">
              <div className="flex items-center gap-3">
                <div className="w-9 h-9 rounded-xl bg-indigo-500/10 border border-indigo-500/20 flex items-center justify-center text-indigo-400">
                  <Upload className="w-5 h-5" />
                </div>
                <div>
                  <h3 className="text-base font-bold text-white">Upload & Protect PDF</h3>
                  <p className="text-xs text-slate-400">FastAPI worker encryption & watermarking</p>
                </div>
              </div>
              <button
                onClick={() => setIsUploadModalOpen(false)}
                className="p-2 rounded-lg text-slate-400 hover:text-white hover:bg-slate-800 transition"
              >
                <XCircle className="w-5 h-5" />
              </button>
            </div>

            <form onSubmit={handleCreateDocument} className="space-y-4">
              <div className="space-y-1.5">
                <label className="text-xs font-semibold text-slate-300">Document Title</label>
                <input
                  type="text"
                  value={newTitle}
                  onChange={(e) => setNewTitle(e.target.value)}
                  placeholder="e.g. Q1 2027 Financial Projections.pdf"
                  className="w-full bg-slate-950 border border-slate-800 rounded-xl px-3.5 py-2.5 text-xs text-slate-100 focus:outline-none focus:ring-2 focus:ring-indigo-500 transition"
                  required
                />
              </div>

              <div className="grid grid-cols-2 gap-4">
                <div className="space-y-1.5">
                  <label className="text-xs font-semibold text-slate-300">Category</label>
                  <select
                    value={newCategory}
                    onChange={(e) => setNewCategory(e.target.value)}
                    className="w-full bg-slate-950 border border-slate-800 rounded-xl px-3.5 py-2.5 text-xs text-slate-100 focus:outline-none focus:ring-2 focus:ring-indigo-500 transition"
                  >
                    <option value="Legal & Fundraising">Legal & Fundraising</option>
                    <option value="Financial">Financial</option>
                    <option value="HR & Governance">HR & Governance</option>
                    <option value="Engineering">Engineering</option>
                  </select>
                </div>

                <div className="space-y-1.5">
                  <label className="text-xs font-semibold text-slate-300">Expiration (Days)</label>
                  <input
                    type="number"
                    value={newExpiresInDays}
                    onChange={(e) => setNewExpiresInDays(e.target.value)}
                    className="w-full bg-slate-950 border border-slate-800 rounded-xl px-3.5 py-2.5 text-xs text-slate-100 focus:outline-none focus:ring-2 focus:ring-indigo-500 transition font-mono"
                  />
                </div>
              </div>

              <div className="space-y-1.5">
                <label className="text-xs font-semibold text-slate-300">Watermark Text</label>
                <input
                  type="text"
                  value={newWatermark}
                  onChange={(e) => setNewWatermark(e.target.value)}
                  className="w-full bg-slate-950 border border-slate-800 rounded-xl px-3.5 py-2.5 text-xs text-slate-100 focus:outline-none focus:ring-2 focus:ring-indigo-500 transition font-mono text-xs"
                />
              </div>

              <div className="pt-4 flex items-center justify-end gap-3 border-t border-slate-800">
                <button
                  type="button"
                  onClick={() => setIsUploadModalOpen(false)}
                  className="px-4 py-2 rounded-xl bg-slate-800 text-slate-300 text-xs font-semibold hover:bg-slate-700 transition"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  className="flex items-center gap-2 px-5 py-2 rounded-xl bg-indigo-600 hover:bg-indigo-500 text-white text-xs font-semibold shadow-lg shadow-indigo-600/30 transition"
                >
                  <Upload className="w-4 h-4" />
                  Encrypt & Publish
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
};
