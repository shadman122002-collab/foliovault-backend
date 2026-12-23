import React, { useState } from 'react';
import { X, Server, Shield, Key, Save, CheckCircle2, AlertTriangle, Database } from 'lucide-react';
import { SecuritySettings } from '../types';

interface ConnectionSetupModalProps {
  isOpen: boolean;
  onClose: () => void;
  settings: SecuritySettings;
  onSaveSettings: (newSettings: SecuritySettings) => void;
}

export const ConnectionSetupModal: React.FC<ConnectionSetupModalProps> = ({
  isOpen,
  onClose,
  settings,
  onSaveSettings,
}) => {
  const [formData, setFormData] = useState<SecuritySettings>(settings);
  const [saved, setSaved] = useState(false);

  if (!isOpen) return null;

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    onSaveSettings(formData);
    setSaved(true);
    setTimeout(() => {
      setSaved(false);
      onClose();
    }, 1000);
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-950/80 backdrop-blur-md animate-fadeIn">
      <div className="w-full max-w-xl bg-slate-900 border border-slate-800 rounded-2xl shadow-2xl overflow-hidden">
        {/* Header */}
        <div className="flex items-center justify-between px-6 py-4 border-b border-slate-800 bg-slate-900/50">
          <div className="flex items-center gap-3">
            <div className="w-9 h-9 rounded-lg bg-indigo-500/10 border border-indigo-500/20 flex items-center justify-center text-indigo-400">
              <Shield className="w-5 h-5" />
            </div>
            <div>
              <h2 className="text-base font-bold text-white">Vault Security & Backend Configuration</h2>
              <p className="text-xs text-slate-400">Manage FastAPI backend endpoint, Neon storage, and device binding rules</p>
            </div>
          </div>
          <button
            onClick={onClose}
            className="p-2 rounded-lg text-slate-400 hover:text-white hover:bg-slate-800 transition"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        {/* Form Body */}
        <form onSubmit={handleSubmit} className="p-6 space-y-5">
          <div className="space-y-1.5">
            <label className="text-xs font-semibold text-slate-300 flex items-center gap-2">
              <Server className="w-3.5 h-3.5 text-indigo-400" />
              FastAPI Backend URL
            </label>
            <input
              type="text"
              value={formData.backendUrl}
              onChange={(e) => setFormData({ ...formData, backendUrl: e.target.value })}
              className="w-full bg-slate-950 border border-slate-800 rounded-xl px-3.5 py-2.5 text-sm text-slate-100 focus:outline-none focus:ring-2 focus:ring-indigo-500/50 focus:border-indigo-500 transition font-mono text-xs"
              placeholder="https://foliovault-backend.internal.run.app"
              required
            />
          </div>

          <div className="space-y-1.5">
            <label className="text-xs font-semibold text-slate-300 flex items-center gap-2">
              <Database className="w-3.5 h-3.5 text-purple-400" />
              Neon Cloud Storage Bucket
            </label>
            <input
              type="text"
              value={formData.neonStorageBucket}
              onChange={(e) => setFormData({ ...formData, neonStorageBucket: e.target.value })}
              className="w-full bg-slate-950 border border-slate-800 rounded-xl px-3.5 py-2.5 text-sm text-slate-100 focus:outline-none focus:ring-2 focus:ring-indigo-500/50 focus:border-indigo-500 transition font-mono text-xs"
              placeholder="foliovault-secure-store-prod"
              required
            />
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
            <div className="space-y-1.5">
              <label className="text-xs font-semibold text-slate-300">Request Nonce TTL (Seconds)</label>
              <input
                type="number"
                value={formData.requestNonceTtlSeconds}
                onChange={(e) => setFormData({ ...formData, requestNonceTtlSeconds: parseInt(e.target.value) || 300 })}
                className="w-full bg-slate-950 border border-slate-800 rounded-xl px-3.5 py-2.5 text-sm text-slate-100 focus:outline-none focus:ring-2 focus:ring-indigo-500/50 transition font-mono"
              />
            </div>

            <div className="space-y-1.5">
              <label className="text-xs font-semibold text-slate-300">Owner Session TTL (Seconds)</label>
              <input
                type="number"
                value={formData.ownerSessionTtlSeconds}
                onChange={(e) => setFormData({ ...formData, ownerSessionTtlSeconds: parseInt(e.target.value) || 86400 })}
                className="w-full bg-slate-950 border border-slate-800 rounded-xl px-3.5 py-2.5 text-sm text-slate-100 focus:outline-none focus:ring-2 focus:ring-indigo-500/50 transition font-mono"
              />
            </div>
          </div>

          {/* Toggles */}
          <div className="space-y-3 pt-2 border-t border-slate-800">
            <label className="flex items-center justify-between p-3 rounded-xl bg-slate-950/60 border border-slate-800/80 cursor-pointer hover:border-slate-700 transition">
              <div className="space-y-0.5">
                <span className="text-xs font-semibold text-slate-200">Strict Device Binding</span>
                <p className="text-[11px] text-slate-400">Enforce one active Android Keystore / Web Enclave device per document.</p>
              </div>
              <input
                type="checkbox"
                checked={formData.deviceBindingStrict}
                onChange={(e) => setFormData({ ...formData, deviceBindingStrict: e.target.checked })}
                className="w-4 h-4 rounded bg-slate-900 border-slate-700 text-indigo-600 focus:ring-indigo-500"
              />
            </label>

            <label className="flex items-center justify-between p-3 rounded-xl bg-slate-950/60 border border-slate-800/80 cursor-pointer hover:border-slate-700 transition">
              <div className="space-y-0.5">
                <span className="text-xs font-semibold text-slate-200">FLAG_SECURE & Watermark Overlay</span>
                <p className="text-[11px] text-slate-400">Prevent screenshots and render dynamic cryptographic watermarks on canvas viewer.</p>
              </div>
              <input
                type="checkbox"
                checked={formData.flagSecureEnabled}
                onChange={(e) => setFormData({ ...formData, flagSecureEnabled: e.target.checked })}
                className="w-4 h-4 rounded bg-slate-900 border-slate-700 text-indigo-600 focus:ring-indigo-500"
              />
            </label>
          </div>

          {/* Footer Actions */}
          <div className="flex items-center justify-end gap-3 pt-3">
            <button
              type="button"
              onClick={onClose}
              className="px-4 py-2 rounded-xl bg-slate-800 text-slate-300 text-xs font-semibold hover:bg-slate-700 transition"
            >
              Cancel
            </button>
            <button
              type="submit"
              className="flex items-center gap-2 px-5 py-2 rounded-xl bg-indigo-600 hover:bg-indigo-500 text-white text-xs font-semibold shadow-lg shadow-indigo-600/30 transition"
            >
              {saved ? (
                <>
                  <CheckCircle2 className="w-4 h-4 text-emerald-300" />
                  Saved!
                </>
              ) : (
                <>
                  <Save className="w-4 h-4" />
                  Save Configuration
                </>
              )}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
};
