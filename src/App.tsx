import React, { useState, useEffect } from 'react';
import { UserRole, DocumentItem, DeviceBinding, RenewalRequest, ChatMessage, AuditLog, SecuritySettings } from './types';
import {
  initialDocuments,
  initialDevices,
  initialRenewalRequests,
  initialChatMessages,
  initialAuditLogs,
  initialSecuritySettings,
} from './mockData';
import { Navbar } from './components/Navbar';
import { OwnerDashboard } from './components/OwnerDashboard';
import { RecipientPortal } from './components/RecipientPortal';
import { SecureReaderModal } from './components/SecureReaderModal';
import { ConnectionSetupModal } from './components/ConnectionSetupModal';

export default function App() {
  const [currentRole, setCurrentRole] = useState<UserRole>('owner');
  const [isSettingsOpen, setIsSettingsOpen] = useState(false);
  const [readerDocument, setReaderDocument] = useState<DocumentItem | null>(null);

  // Persistent State via localStorage
  const [documents, setDocuments] = useState<DocumentItem[]>(() => {
    const saved = localStorage.getItem('foliovault_documents');
    return saved ? JSON.parse(saved) : initialDocuments;
  });

  const [devices, setDevices] = useState<DeviceBinding[]>(() => {
    const saved = localStorage.getItem('foliovault_devices');
    return saved ? JSON.parse(saved) : initialDevices;
  });

  const [renewalRequests, setRenewalRequests] = useState<RenewalRequest[]>(() => {
    const saved = localStorage.getItem('foliovault_renewals');
    return saved ? JSON.parse(saved) : initialRenewalRequests;
  });

  const [chatMessages, setChatMessages] = useState<ChatMessage[]>(() => {
    const saved = localStorage.getItem('foliovault_chats');
    return saved ? JSON.parse(saved) : initialChatMessages;
  });

  const [auditLogs, setAuditLogs] = useState<AuditLog[]>(() => {
    const saved = localStorage.getItem('foliovault_audits');
    return saved ? JSON.parse(saved) : initialAuditLogs;
  });

  const [settings, setSettings] = useState<SecuritySettings>(() => {
    const saved = localStorage.getItem('foliovault_settings');
    return saved ? JSON.parse(saved) : initialSecuritySettings;
  });

  useEffect(() => {
    localStorage.setItem('foliovault_documents', JSON.stringify(documents));
  }, [documents]);

  useEffect(() => {
    localStorage.setItem('foliovault_devices', JSON.stringify(devices));
  }, [devices]);

  useEffect(() => {
    localStorage.setItem('foliovault_renewals', JSON.stringify(renewalRequests));
  }, [renewalRequests]);

  useEffect(() => {
    localStorage.setItem('foliovault_chats', JSON.stringify(chatMessages));
  }, [chatMessages]);

  useEffect(() => {
    localStorage.setItem('foliovault_audits', JSON.stringify(auditLogs));
  }, [auditLogs]);

  useEffect(() => {
    localStorage.setItem('foliovault_settings', JSON.stringify(settings));
  }, [settings]);

  // Handlers
  const handleUploadDocument = (newDoc: DocumentItem) => {
    setDocuments((prev) => [newDoc, ...prev]);
    const newLog: AuditLog = {
      id: `log-${Date.now()}`,
      timestamp: new Date().toISOString().replace('T', ' ').substring(0, 16),
      actor: currentRole === 'owner' ? 'Alex Vance (Owner)' : 'Protected Reader',
      action: 'PDF Upload & Encryption',
      target: newDoc.title,
      status: 'success',
      details: 'Encrypted via FastAPI storage worker with AES-256-GCM.',
    };
    setAuditLogs((prev) => [newLog, ...prev]);
  };

  const handleRevokeDevice = (deviceId: string) => {
    setDevices((prev) =>
      prev.map((d) => (d.id === deviceId ? { ...d, status: 'revoked' as const } : d))
    );
    const newLog: AuditLog = {
      id: `log-${Date.now()}`,
      timestamp: new Date().toISOString().replace('T', ' ').substring(0, 16),
      actor: 'Alex Vance (Owner)',
      action: 'Device Binding Revocation',
      target: deviceId,
      status: 'warning',
      details: 'Active cryptographic device fingerprint revoked by security policy.',
    };
    setAuditLogs((prev) => [newLog, ...prev]);
  };

  const handleHandleRenewal = (renewalId: string, approved: boolean) => {
    setRenewalRequests((prev) =>
      prev.map((r) => (r.id === renewalId ? { ...r, status: approved ? 'approved' : 'rejected' } : r))
    );
  };

  const handleRequestRenewal = (documentId: string, documentTitle: string, requestedDays: number, reason: string) => {
    const newReq: RenewalRequest = {
      id: `ren-${Date.now()}`,
      documentId,
      documentTitle,
      recipientEmail: 'reader@foliovault.internal',
      requestedDays,
      reason,
      status: 'pending',
      createdAt: new Date().toISOString().replace('T', ' ').substring(0, 16),
    };
    setRenewalRequests((prev) => [newReq, ...prev]);
  };

  const handleSendChatMessage = (documentId: string, content: string) => {
    const newMsg: ChatMessage = {
      id: `chat-${Date.now()}`,
      documentId,
      senderName: currentRole === 'owner' ? 'Alex Vance (Owner)' : 'Venture Partner (Reader)',
      senderRole: currentRole,
      content,
      timestamp: new Date().toISOString().replace('T', ' ').substring(0, 16),
      moderated: false,
    };
    setChatMessages((prev) => [...prev, newMsg]);
  };

  return (
    <div className="min-h-screen bg-slate-950 text-slate-100 flex flex-col">
      <Navbar
        currentRole={currentRole}
        onRoleChange={setCurrentRole}
        onOpenSettings={() => setIsSettingsOpen(true)}
        backendUrl={settings.backendUrl}
      />

      <main className="flex-1 pb-16">
        {currentRole === 'owner' ? (
          <OwnerDashboard
            documents={documents}
            devices={devices}
            renewalRequests={renewalRequests}
            chatMessages={chatMessages}
            auditLogs={auditLogs}
            onOpenReader={(doc) => setReaderDocument(doc)}
            onUploadDocument={handleUploadDocument}
            onRevokeDevice={handleRevokeDevice}
            onHandleRenewal={handleHandleRenewal}
            onSendChatMessage={handleSendChatMessage}
          />
        ) : (
          <RecipientPortal
            documents={documents}
            chatMessages={chatMessages}
            auditLogs={auditLogs}
            renewalRequests={renewalRequests}
            onOpenReader={(doc) => setReaderDocument(doc)}
            onRequestRenewal={handleRequestRenewal}
            onSendChatMessage={handleSendChatMessage}
          />
        )}
      </main>

      {/* Secure Reader Modal */}
      <SecureReaderModal
        document={readerDocument}
        isOpen={Boolean(readerDocument)}
        onClose={() => setReaderDocument(null)}
      />

      {/* Settings Modal */}
      <ConnectionSetupModal
        isOpen={isSettingsOpen}
        onClose={() => setIsSettingsOpen(false)}
        settings={settings}
        onSaveSettings={setSettings}
      />
    </div>
  );
}
