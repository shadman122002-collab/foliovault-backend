# FolioVault

FolioVault is a secure private PDF protection and vault platform featuring Android Keystore device binding, FLAG_SECURE watermarked viewer, and encrypted cloud storage.

## Features

- **Owner Portal**: Upload and encrypt PDFs with FastAPI storage integration, set expiration policies, watermark text, manage bound devices, approve renewal requests, and moderate secure chat.
- **Protected Reader Portal**: Browse authorized documents, verify activation tokens & Proof of Possession via HMAC challenges, and communicate securely with document owners.
- **Secure Watermarked Viewer**: Inspect encrypted PDF pages with dynamic repeating watermarks, zoom controls, page navigation, and simulated anti-screenshot `FLAG_SECURE` protection.
- **Audit Logs & Security Settings**: Real-time audit trail of access attempts, decryption challenges, and security policy violations.

## Tech Stack

- React 19 + TypeScript + Vite
- Tailwind CSS v4 + Lucide Icons
- Persistent Local Storage & FastAPI Backend simulation
