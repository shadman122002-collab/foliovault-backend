export type UserRole = 'owner' | 'recipient';

export interface DocumentItem {
  id: string;
  title: string;
  category: string;
  fileSize: string;
  pageCount: number;
  uploadedAt: string;
  expiresAt: string;
  encrypted: boolean;
  watermarkText: string;
  activeDeviceId: string | null;
  activeDeviceName: string | null;
  status: 'active' | 'revoked' | 'expired' | 'preparing';
  downloadsCount: number;
}

export interface DeviceBinding {
  id: string;
  documentId: string;
  documentTitle: string;
  deviceName: string;
  deviceType: 'Android Keystore' | 'Web Crypto Secure Enclave' | 'iOS Secure Enclave';
  fingerprint: string;
  registeredAt: string;
  lastActive: string;
  status: 'active' | 'revoked';
  ipAddress: string;
}

export interface RenewalRequest {
  id: string;
  documentId: string;
  documentTitle: string;
  recipientEmail: string;
  requestedDays: number;
  reason: string;
  status: 'pending' | 'approved' | 'rejected';
  createdAt: string;
}

export interface ChatMessage {
  id: string;
  documentId: string;
  senderName: string;
  senderRole: UserRole;
  content: string;
  timestamp: string;
  moderated: boolean;
  flaggedReason?: string;
}

export interface AuditLog {
  id: string;
  timestamp: string;
  actor: string;
  action: string;
  target: string;
  status: 'success' | 'warning' | 'blocked';
  details: string;
}

export interface SecuritySettings {
  deviceBindingStrict: boolean;
  flagSecureEnabled: boolean;
  requestNonceTtlSeconds: number;
  ownerSessionTtlSeconds: number;
  watermarkOpacity: number;
  autoRevokeOnScreenshot: boolean;
  backendUrl: string;
  neonStorageBucket: string;
}
