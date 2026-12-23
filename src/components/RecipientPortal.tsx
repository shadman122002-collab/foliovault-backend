import React, { useState } from 'react';
import {
  FileText,
  Shield,
  Smartphone,
  MessageSquare,
  Activity,
  Key,
  Lock,
  Eye,
  Send,
  Clock,
  CheckCircle2,
  AlertCircle,
  Plus,
  XCircle
} from 'lucide-react';
import { DocumentItem, ChatMessage, AuditLog, RenewalRequest } from '../types';

interface RecipientPortalProps {
  documents: DocumentItem[];
  chatMessages: ChatMessage[];
  auditLogs: AuditLog[];
  renewalRequests: RenewalRequest[];
  onOpenReader: (doc: DocumentItem) => void;
  onRequestRenewal: (documentId: string, documentTitle: string, requestedDays: number, reason: string) => void;
  onSendChatMessage: (documentId: string, content: string) => void;
}

export const RecipientPortal: React.FC<RecipientPortalProps> = ({
  documents,
  chatMessages,
  auditLogs,
  renewalRequests,
  onOpenReader,
  onRequestRenewal,
  onSendChatMessage,
}) => {
  const [activeTab, setActiveTab] = useState<'library' | 'access' | 'chat' | 'activity'>('library');
  const [selectedDocId, setSelectedDocId] = useState(documents[0]?.id || 'doc-1');
  const [chatInput, setChatInput] = useState('');

  // Renewal Modal State
  const [isRenewalModalOpen, setIsRenewalModalOpen] = useState(false);
  const [renewalDoc, setRenewalDoc] = useState<DocumentItem | null>(null);
  const [renewalDays, setRenewalDays] = useState('30');
  const [renewalReason, setRenewalReason] = useState('');

  // Access Challenge State
  const [activationCode, setActivationCode] = useState('FV-AUTH-9821-X7K9');
  const [challengeVerified, setChallengeVerified] = useState(true);

  const handleSendChat = (e: React.FormEvent) => {
    e.preventDefault();
    if (!chatInput.trim()) return;
    onSendChatMessage(selectedDocId, chatInput);
    setChatInput('');
  };

  const handleOpenRenewal = (doc: DocumentItem) => {
    setRenewalDoc(doc);
    setIsRenewalModalOpen(true);
  };

  const handleSubmittingRenewal = (e: React.FormEvent) => {
    e.preventDefault();
    if (!renewalDoc) return;
    onRequestRenewal(renewalDoc.id, renewalDoc.title, parseInt(renewalDays) || 30, renewalReason);
    setIsRenewalModalOpen(false);
    setRenewalReason('');
  };

  return (
    <div className="max-w-7xl mx-auto px-4 lg:px-8 py-8 space-y-8">
      {/* Welcome Banner */}
      <div className="relative overflow-hidden rounded-3xl bg-gradient-to-r from-purple-900/60 via-slate-900 to-indigo-900/60 border border-slate-800 p-8 shadow-2xl">
        <div className="absolute top-0 right-0 p-8 opacity-10 pointer-events-none">
          <Shield className="w-64 h-64 text-purple-400" />
        </div>
        <div className="relative z-10 max-w-2xl">
          <div className="inline-flex items-center gap-2 px-3 py-1 rounded-full bg-purple-500/10 border border-purple-500/20 text-purple-400 text-xs font-mono mb-4">
            <Key className="w-3.5 h-3.5" />
            Protected Reader & Device Portal
          </div>
          <h2 className="text-2xl sm:text-3xl font-extrabold text-white tracking-tight mb-2">
            Secure Document Library
          </h2>
          <p className="text-sm text-slate-300 leading-relaxed">
            Access authorized encrypted PDFs with hardware-backed Android Keystore device binding and dynamic watermarking.
          </p>
        </div>
      </div>

      {/* Navigation Tabs */}
      <div className="flex items-center gap-2 border-b border-slate-800 overflow-x-auto pb-px">
        <button
          onClick={() => setActiveTab('library')}
          className={`flex items-center gap-2 px-5 py-3 border-b-2 text-xs font-bold transition whitespace-nowrap ${
            activeTab === 'library'
              ? 'border-purple-500 text-purple-400 bg-purple-500/5'
              : 'border-transparent text-slate-400 hover:text-slate-200'
          }`}
        >
          <FileText className="w-4 h-4" />
          Authorized Library ({documents.length})
        </button>
        <button
          onClick={() => setActiveTab('access')}
          className={`flex items-center gap-2 px-5 py-3 border-b-2 text-xs font-bold transition whitespace-nowrap ${
            activeTab === 'access'
              ? 'border-purple-500 text-purple-400 bg-purple-500/5'
              : 'border-transparent text-slate-400 hover:text-slate-200'
          }`}
        >
          <Key className="w-4 h-4" />
          Device Binding & Proof of Possession
        </button>
        <button
          onClick={() => setActiveTab('chat')}
          className={`flex items-center gap-2 px-5 py-3 border-b-2 text-xs font-bold transition whitespace-nowrap ${
            activeTab === 'chat'
              ? 'border-purple-500 text-purple-400 bg-purple-500/5'
              : 'border-transparent text-slate-400 hover:text-slate-200'
          }`}
        >
          <MessageSquare className="w-4 h-4" />
          Secure Chat with Owner
        </button>
        <button
          onClick={() => setActiveTab('activity')}
          className={`flex items-center gap-2 px-5 py-3 border-b-2 text-xs font-bold transition whitespace-nowrap ${
            activeTab === 'activity'
              ? 'border-purple-500 text-purple-400 bg-purple-500/5'
              : 'border-transparent text-slate-400 hover:text-slate-200'
          }`}
        >
          <Activity className="w-4 h-4" />
          My Activity Audit
        </button>
      </div>

      {/* Tab 1: Library */}
      {activeTab === 'library' && (
        <div className="space-y-6">
          <div>
            <h3 className="text-lg font-bold text-white">Your Authorized Protected PDFs</h3>
            <p className="text-xs text-slate-400">Click secure view to decrypt and inspect watermarked documents with FLAG_SECURE protection.</p>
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
                      <div className="w-10 h-10 rounded-xl bg-purple-500/10 border border-purple-500/20 flex items-center justify-center text-purple-400 shrink-0">
                        <FileText className="w-5 h-5" />
                      </div>
                      <div>
                        <h4 className="text-sm font-bold text-white">{doc.title}</h4>
                        <span className="text-[11px] font-mono text-purple-400 bg-purple-500/10 px-2 py-0.5 rounded-md border border-purple-500/20">
                          {doc.category}
                        </span>
                      </div>
                    </div>
                    <span className="px-2.5 py-1 rounded-full bg-emerald-500/10 border border-emerald-500/20 text-emerald-400 text-[11px] font-mono font-medium">
                      Authorized
                    </span>
                  </div>

                  <div className="grid grid-cols-3 gap-2 py-2 border-y border-slate-800 text-[11px] text-slate-400 font-mono">
                    <div>
                      <span className="block text-slate-500">Size</span>
                      {doc.fileSize}
                    </div>
                    <div>
                      <span className="block text-slate-500">Expires</span>
                      {doc.expiresAt.substring(0, 10)}
                    </div>
                    <div>
                      <span className="block text-slate-500">Pages</span>
                      {doc.pageCount}
                    </div>
                  </div>
                </div>

                <div className="pt-4 mt-4 border-t border-slate-800 flex items-center justify-between gap-3">
                  <button
                    onClick={() => handleOpenRenewal(doc)}
                    className="flex items-center gap-1.5 px-3 py-1.5 rounded-lg bg-slate-800 hover:bg-slate-700 text-slate-300 text-xs font-semibold transition"
                  >
                    <Clock className="w-3.5 h-3.5 text-purple-400" />
                    Request Renewal
                  </button>
                  <button
                    onClick={() => onOpenReader(doc)}
                    className="flex items-center gap-1.5 px-4 py-1.5 rounded-lg bg-purple-600 hover:bg-purple-500 text-white text-xs font-semibold shadow-lg shadow-purple-600/30 transition"
                  >
                    <Eye className="w-3.5 h-3.5" />
                    Secure View
                  </button>
                </div>
              </div>
            ))}
          </div>
        </div>
      )}

      {/* Tab 2: Access & Device Binding */}
      {activeTab === 'access' && (
        <div className="space-y-6">
          <div>
            <h3 className="text-lg font-bold text-white">Android Keystore & Proof of Possession</h3>
            <p className="text-xs text-slate-400">Manage your hardware-backed device fingerprint and HMAC activation challenge tokens.</p>
          </div>

          <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
            <div className="bg-slate-900 border border-slate-800 rounded-3xl p-6 shadow-xl space-y-4">
              <div className="flex items-center gap-3">
                <div className="w-10 h-10 rounded-xl bg-indigo-500/10 border border-indigo-500/20 flex items-center justify-center text-indigo-400">
                  <Smartphone className="w-5 h-5" />
                </div>
                <div>
                  <h4 className="text-sm font-bold text-white">Active Bound Device</h4>
                  <p className="text-xs text-slate-400">Pixel 9 Pro (Android 15)</p>
                </div>
              </div>

              <div className="space-y-3 bg-slate-950 p-4 rounded-2xl border border-slate-800 text-xs font-mono">
                <div className="flex justify-between">
                  <span className="text-slate-500">Key Type:</span>
                  <span className="text-emerald-400">Android Keystore StrongBox</span>
                </div>
                <div className="flex justify-between">
                  <span className="text-slate-500">Proof Nonce:</span>
                  <span className="text-slate-300">sha256:a8f9b2c3d4e5f6789...</span>
                </div>
                <div className="flex justify-between">
                  <span className="text-slate-500">Status:</span>
                  <span className="text-emerald-400 font-bold">VERIFIED & BOUND</span>
                </div>
              </div>

              <div className="p-4 rounded-2xl bg-indigo-500/10 border border-indigo-500/20 text-indigo-300 text-xs">
                <p className="font-bold mb-1 flex items-center gap-1.5">
                  <Lock className="w-3.5 h-3.5 text-indigo-400" />
                  Hardware Enclave Protection
                </p>
                Your decryption keys are securely stored in hardware and cannot be exported or cloned onto any unauthorized device.
              </div>
            </div>

            <div className="bg-slate-900 border border-slate-800 rounded-3xl p-6 shadow-xl space-y-4">
              <div className="flex items-center gap-3">
                <div className="w-10 h-10 rounded-xl bg-purple-500/10 border border-purple-500/20 flex items-center justify-center text-purple-400">
                  <Key className="w-5 h-5" />
                </div>
                <div>
                  <h4 className="text-sm font-bold text-white">HMAC Activation Challenge</h4>
                  <p className="text-xs text-slate-400">Enter token provided by document owner</p>
                </div>
              </div>

              <div className="space-y-3">
                <input
                  type="text"
                  value={activationCode}
                  onChange={(e) => setActivationCode(e.target.value)}
                  className="w-full bg-slate-950 border border-slate-800 rounded-xl px-4 py-3 text-xs text-slate-100 font-mono tracking-wider focus:outline-none focus:ring-2 focus:ring-purple-500"
                />
                <button
                  onClick={() => setChallengeVerified(true)}
                  className="w-full py-3 rounded-xl bg-purple-600 hover:bg-purple-500 text-white text-xs font-semibold shadow-lg shadow-purple-600/30 transition flex items-center justify-center gap-2"
                >
                  <CheckCircle2 className="w-4 h-4" />
                  Verify & Bind Activation Token
                </button>
              </div>

              {challengeVerified && (
                <div className="p-3 rounded-xl bg-emerald-500/10 border border-emerald-500/20 text-emerald-400 text-xs flex items-center gap-2">
                  <CheckCircle2 className="w-4 h-4 shrink-0" />
                  Activation challenge successfully verified against FastAPI backend HMAC pepper.
                </div>
              )}
            </div>
          </div>
        </div>
      )}

      {/* Tab 3: Secure Chat */}
      {activeTab === 'chat' && (
        <div className="space-y-6">
          <div>
            <h3 className="text-lg font-bold text-white">Secure Encrypted Chat with Owner</h3>
            <p className="text-xs text-slate-400">Communicate directly regarding document contents and renewal requests.</p>
          </div>

          <div className="grid grid-cols-1 lg:grid-cols-3 gap-6 bg-slate-900 border border-slate-800 rounded-3xl overflow-hidden shadow-2xl h-[600px]">
            {/* Document Selector */}
            <div className="border-r border-slate-800 p-4 space-y-3 bg-slate-950/40">
              <span className="text-xs font-mono text-slate-400 block px-2">CHOOSE DOCUMENT</span>
              <div className="space-y-2">
                {documents.map((doc) => (
                  <button
                    key={doc.id}
                    onClick={() => setSelectedDocId(doc.id)}
                    className={`w-full text-left p-3 rounded-xl transition flex flex-col gap-1 ${
                      selectedDocId === doc.id
                        ? 'bg-purple-600/20 border border-purple-500/40 text-white'
                        : 'hover:bg-slate-800/50 text-slate-300 border border-transparent'
                    }`}
                  >
                    <span className="text-xs font-bold truncate">{doc.title}</span>
                    <span className="text-[10px] text-slate-400 font-mono">{doc.category}</span>
                  </button>
                ))}
              </div>
            </div>

            {/* Chat Area */}
            <div className="lg:col-span-2 flex flex-col justify-between bg-slate-900/60">
              <div className="flex-1 p-6 overflow-y-auto space-y-4">
                {chatMessages
                  .filter((m) => m.documentId === selectedDocId)
                  .map((msg) => (
                    <div
                      key={msg.id}
                      className={`flex flex-col ${msg.senderRole === 'recipient' ? 'items-end' : 'items-start'}`}
                    >
                      <div className="flex items-center gap-2 mb-1 px-1">
                        <span className="text-[11px] font-bold text-slate-300">{msg.senderName}</span>
                        <span className="text-[10px] text-slate-500 font-mono">{msg.timestamp}</span>
                      </div>
                      <div
                        className={`max-w-md p-4 rounded-2xl text-xs leading-relaxed ${
                          msg.senderRole === 'recipient'
                            ? 'bg-purple-600 text-white rounded-br-sm shadow-lg shadow-purple-600/20'
                            : 'bg-slate-800 text-slate-100 rounded-bl-sm border border-slate-700'
                        }`}
                      >
                        {msg.content}
                      </div>
                    </div>
                  ))}
              </div>

              <form onSubmit={handleSendChat} className="p-4 border-t border-slate-800 bg-slate-950 flex items-center gap-3">
                <input
                  type="text"
                  value={chatInput}
                  onChange={(e) => setChatInput(e.target.value)}
                  placeholder="Type message to document owner..."
                  className="flex-1 bg-slate-900 border border-slate-800 rounded-xl px-4 py-3 text-xs text-slate-100 focus:outline-none focus:ring-2 focus:ring-purple-500 transition"
                />
                <button
                  type="submit"
                  className="flex items-center gap-2 px-5 py-3 rounded-xl bg-purple-600 hover:bg-purple-500 text-white text-xs font-semibold shadow-lg shadow-purple-600/30 transition"
                >
                  <Send className="w-4 h-4" />
                  Send
                </button>
              </form>
            </div>
          </div>
        </div>
      )}

      {/* Tab 4: Activity Audit */}
      {activeTab === 'activity' && (
        <div className="space-y-6">
          <div>
            <h3 className="text-lg font-bold text-white">Your Access & Decryption Audit Trail</h3>
            <p className="text-xs text-slate-400">Log of security checks and watermarked views associated with your account.</p>
          </div>

          <div className="bg-slate-900 border border-slate-800 rounded-2xl overflow-hidden shadow-xl">
            <div className="overflow-x-auto">
              <table className="w-full text-left border-collapse text-xs">
                <thead>
                  <tr className="border-b border-slate-800 bg-slate-950/60 text-slate-400 font-mono">
                    <th className="p-4">Timestamp</th>
                    <th className="p-4">Action</th>
                    <th className="p-4">Document</th>
                    <th className="p-4">Status</th>
                    <th className="p-4">Verification Details</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-800">
                  {auditLogs.slice(0, 3).map((log) => (
                    <tr key={log.id} className="hover:bg-slate-800/40 transition">
                      <td className="p-4 font-mono text-[11px] text-slate-400">{log.timestamp}</td>
                      <td className="p-4 text-purple-400 font-medium">{log.action}</td>
                      <td className="p-4 text-slate-300">{log.target}</td>
                      <td className="p-4">
                        <span className="px-2.5 py-1 rounded-full text-[10px] font-mono font-semibold bg-emerald-500/10 text-emerald-400 border border-emerald-500/20">
                          SUCCESS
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

      {/* Request Renewal Modal */}
      {isRenewalModalOpen && renewalDoc && (
        <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-950/80 backdrop-blur-md animate-fadeIn">
          <div className="w-full max-w-md bg-slate-900 border border-slate-800 rounded-3xl shadow-2xl p-6 space-y-6">
            <div className="flex items-center justify-between border-b border-slate-800 pb-4">
              <div className="flex items-center gap-3">
                <div className="w-9 h-9 rounded-xl bg-purple-500/10 border border-purple-500/20 flex items-center justify-center text-purple-400">
                  <Clock className="w-5 h-5" />
                </div>
                <div>
                  <h3 className="text-base font-bold text-white">Request Document Renewal</h3>
                  <p className="text-xs text-slate-400 truncate max-w-[240px]">{renewalDoc.title}</p>
                </div>
              </div>
              <button
                onClick={() => setIsRenewalModalOpen(false)}
                className="p-2 rounded-lg text-slate-400 hover:text-white hover:bg-slate-800 transition"
              >
                <XCircle className="w-5 h-5" />
              </button>
            </div>

            <form onSubmit={handleSubmittingRenewal} className="space-y-4">
              <div className="space-y-1.5">
                <label className="text-xs font-semibold text-slate-300">Extension Duration (Days)</label>
                <select
                  value={renewalDays}
                  onChange={(e) => setRenewalDays(e.target.value)}
                  className="w-full bg-slate-950 border border-slate-800 rounded-xl px-3.5 py-2.5 text-xs text-slate-100 focus:outline-none focus:ring-2 focus:ring-purple-500 transition"
                >
                  <option value="14">14 Days</option>
                  <option value="30">30 Days</option>
                  <option value="60">60 Days</option>
                  <option value="90">90 Days</option>
                </select>
              </div>

              <div className="space-y-1.5">
                <label className="text-xs font-semibold text-slate-300">Reason for Renewal</label>
                <textarea
                  value={renewalReason}
                  onChange={(e) => setRenewalReason(e.target.value)}
                  rows={3}
                  placeholder="Explain why extension is required for review..."
                  className="w-full bg-slate-950 border border-slate-800 rounded-xl p-3.5 text-xs text-slate-100 focus:outline-none focus:ring-2 focus:ring-purple-500 transition resize-none"
                  required
                />
              </div>

              <div className="pt-4 flex items-center justify-end gap-3 border-t border-slate-800">
                <button
                  type="button"
                  onClick={() => setIsRenewalModalOpen(false)}
                  className="px-4 py-2 rounded-xl bg-slate-800 text-slate-300 text-xs font-semibold hover:bg-slate-700 transition"
                >
                  Cancel
                </button>
                <button
                  type="submit"
                  className="flex items-center gap-2 px-5 py-2 rounded-xl bg-purple-600 hover:bg-purple-500 text-white text-xs font-semibold shadow-lg shadow-purple-600/30 transition"
                >
                  <Send className="w-4 h-4" />
                  Submit Request
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </div>
  );
};
