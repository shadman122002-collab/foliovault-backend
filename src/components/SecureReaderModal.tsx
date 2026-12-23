import React, { useState } from 'react';
import { X, ShieldAlert, ZoomIn, ZoomOut, ChevronLeft, ChevronRight, Lock, Printer, Download, Eye, AlertCircle } from 'lucide-react';
import { DocumentItem } from '../types';

interface SecureReaderModalProps {
  document: DocumentItem | null;
  isOpen: boolean;
  onClose: () => void;
}

export const SecureReaderModal: React.FC<SecureReaderModalProps> = ({
  document,
  isOpen,
  onClose,
}) => {
  const [currentPage, setCurrentPage] = useState(1);
  const [zoomLevel, setZoomLevel] = useState(100);
  const [screenshotBlocked, setScreenshotBlocked] = useState(false);

  if (!isOpen || !document) return null;

  const totalPages = document.pageCount || 10;

  const handleZoomIn = () => setZoomLevel((prev) => Math.min(prev + 25, 200));
  const handleZoomOut = () => setZoomLevel((prev) => Math.max(prev - 25, 75));

  const handleSimulateScreenshot = () => {
    setScreenshotBlocked(true);
    setTimeout(() => setScreenshotBlocked(false), 3000);
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/90 backdrop-blur-lg p-2 sm:p-6 animate-fadeIn">
      {/* Screenshot Shield Alert Toast */}
      {screenshotBlocked && (
        <div className="absolute top-6 z-50 flex items-center gap-3 px-5 py-3 rounded-2xl bg-rose-500 text-white shadow-2xl animate-bounce">
          <ShieldAlert className="w-5 h-5" />
          <div>
            <p className="text-xs font-bold">FLAG_SECURE Interception Triggered!</p>
            <p className="text-[11px] opacity-90">Screen capture and recording attempts are prohibited by Android Keystore policy.</p>
          </div>
        </div>
      )}

      <div className="w-full max-w-5xl h-[92vh] bg-slate-900 border border-slate-800 rounded-3xl shadow-2xl flex flex-col overflow-hidden relative">
        {/* Top Header Bar */}
        <div className="flex items-center justify-between px-6 py-3.5 border-b border-slate-800 bg-slate-900/90">
          <div className="flex items-center gap-3 truncate">
            <div className="w-8 h-8 rounded-lg bg-indigo-500/10 border border-indigo-500/20 flex items-center justify-center text-indigo-400 shrink-0">
              <Lock className="w-4 h-4" />
            </div>
            <div className="truncate">
              <h3 className="text-sm font-bold text-white truncate">{document.title}</h3>
              <p className="text-[11px] text-slate-400 flex items-center gap-2">
                <span className="text-emerald-400 font-mono">● AES-256-GCM Encrypted</span>
                <span>•</span>
                <span>Active Device: Pixel 9 Pro (Keystore Bound)</span>
              </p>
            </div>
          </div>

          <div className="flex items-center gap-2">
            <button
              onClick={handleSimulateScreenshot}
              title="Test Screen Capture Block (FLAG_SECURE)"
              className="hidden sm:flex items-center gap-1.5 px-3 py-1.5 rounded-lg bg-rose-500/10 hover:bg-rose-500/20 border border-rose-500/30 text-rose-400 text-xs font-semibold transition"
            >
              <ShieldAlert className="w-3.5 h-3.5" />
              Test FLAG_SECURE
            </button>
            <button
              onClick={onClose}
              className="p-2 rounded-lg text-slate-400 hover:text-white hover:bg-slate-800 transition"
            >
              <X className="w-5 h-5" />
            </button>
          </div>
        </div>

        {/* Viewer Toolbar */}
        <div className="flex items-center justify-between px-6 py-2 bg-slate-950/60 border-b border-slate-800 text-xs text-slate-300">
          <div className="flex items-center gap-2">
            <button
              onClick={() => setCurrentPage((p) => Math.max(p - 1, 1))}
              disabled={currentPage === 1}
              className="p-1 rounded bg-slate-800 hover:bg-slate-700 disabled:opacity-50 transition"
            >
              <ChevronLeft className="w-4 h-4" />
            </button>
            <span className="font-mono text-xs px-2">
              Page {currentPage} of {totalPages}
            </span>
            <button
              onClick={() => setCurrentPage((p) => Math.min(p + 1, totalPages))}
              disabled={currentPage === totalPages}
              className="p-1 rounded bg-slate-800 hover:bg-slate-700 disabled:opacity-50 transition"
            >
              <ChevronRight className="w-4 h-4" />
            </button>
          </div>

          <div className="flex items-center gap-3">
            <button onClick={handleZoomOut} className="p-1 rounded bg-slate-800 hover:bg-slate-700 transition">
              <ZoomOut className="w-4 h-4" />
            </button>
            <span className="font-mono text-xs w-12 text-center">{zoomLevel}%</span>
            <button onClick={handleZoomIn} className="p-1 rounded bg-slate-800 hover:bg-slate-700 transition">
              <ZoomIn className="w-4 h-4" />
            </button>
          </div>
        </div>

        {/* Document Canvas / Reader Area with Watermark */}
        <div className="flex-1 overflow-auto bg-slate-950 p-6 flex items-center justify-center relative select-none">
          {/* Dynamic Repeating Watermark Overlay */}
          <div className="absolute inset-0 pointer-events-none overflow-hidden flex flex-wrap content-around justify-around opacity-15 rotate-[-25deg] z-10">
            {Array.from({ length: 12 }).map((_, i) => (
              <div key={i} className="text-white font-mono text-sm tracking-wider whitespace-nowrap p-12">
                {document.watermarkText} • USER: shadmansakib476@gmail.com • {new Date().toLocaleDateString()}
              </div>
            ))}
          </div>

          {/* Simulated Document Page Container */}
          <div
            className="bg-white text-slate-950 shadow-2xl rounded-xl p-12 transition-all duration-300 relative flex flex-col justify-between"
            style={{
              width: `${Math.round(650 * (zoomLevel / 100))}px`,
              minHeight: `${Math.round(850 * (zoomLevel / 100))}px`,
            }}
          >
            {/* Page Header */}
            <div className="border-b border-slate-200 pb-4 mb-6 flex justify-between items-center text-xs font-mono text-slate-500">
              <span>FOLIOVAULT SECURE READER // ID: {document.id}</span>
              <span>CLASSIFIED DOCUMENT</span>
            </div>

            {/* Page Content Mock */}
            <div className="space-y-4 my-auto py-8">
              <div className="w-3/4 h-8 bg-slate-200 rounded-lg animate-pulse-subtle"></div>
              <div className="space-y-2">
                <div className="w-full h-4 bg-slate-100 rounded"></div>
                <div className="w-full h-4 bg-slate-100 rounded"></div>
                <div className="w-5/6 h-4 bg-slate-100 rounded"></div>
              </div>
              <div className="w-1/2 h-6 bg-slate-200 rounded-lg my-4"></div>
              <div className="space-y-2">
                <div className="w-full h-4 bg-slate-100 rounded"></div>
                <div className="w-full h-4 bg-slate-100 rounded"></div>
                <div className="w-4/5 h-4 bg-slate-100 rounded"></div>
                <div className="w-9/10 h-4 bg-slate-100 rounded"></div>
              </div>

              <div className="p-4 rounded-xl bg-indigo-50 border border-indigo-100 text-indigo-900 text-xs my-6">
                <p className="font-bold mb-1 flex items-center gap-1.5">
                  <Lock className="w-3.5 h-3.5 text-indigo-600" />
                  Protected Page Rendered via FastAPI Worker
                </p>
                <p className="text-slate-600 text-[11px]">
                  This document page has been dynamically decrypted in RAM, rendered at 300 DPI, and protected with hardware-backed cryptographic proof verification. Printing and copying are strictly disabled.
                </p>
              </div>
            </div>

            {/* Page Footer */}
            <div className="border-t border-slate-200 pt-4 mt-6 flex justify-between items-center text-xs text-slate-400 font-mono">
              <span>Page {currentPage} of {totalPages}</span>
              <span>Device Fingerprint: sha256:a8f9b2c...</span>
            </div>
          </div>
        </div>

        {/* Bottom Bar */}
        <div className="px-6 py-3 bg-slate-900 border-t border-slate-800 flex items-center justify-between text-xs text-slate-400">
          <div className="flex items-center gap-2">
            <AlertCircle className="w-4 h-4 text-emerald-400" />
            <span>Right-click and text selection are locked by FolioVault Secure Engine.</span>
          </div>
          <button
            onClick={onClose}
            className="px-4 py-1.5 rounded-lg bg-slate-800 hover:bg-slate-700 text-white font-medium transition"
          >
            Close Viewer
          </button>
        </div>
      </div>
    </div>
  );
};
