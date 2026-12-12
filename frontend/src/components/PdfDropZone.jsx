import { useRef, useState } from 'react';
import { useToast } from '../context/ToastContext';
import { IconUpload } from './Icons';

const MAX_PDF_BYTES = 25 * 1024 * 1024;

export function PdfDropZone({
  onFileSelected,
  uploading = false,
  label = 'Arrastra un PDF aquí o haz clic para seleccionar',
  hint = 'Solo archivos .pdf (máximo 25 MB)',
  disabled = false,
}) {
  const inputRef = useRef(null);
  const toast = useToast();
  const [dragging, setDragging] = useState(false);

  const validateAndEmit = (file) => {
    if (!file) return;
    const isPdfExt = file.name.toLowerCase().endsWith('.pdf');
    if (!isPdfExt) {
      toast.error('Solo se permiten archivos con extensión .pdf');
      return;
    }
    if (file.size === 0) {
      toast.error('El archivo seleccionado está vacío.');
      return;
    }
    if (file.size > MAX_PDF_BYTES) {
      toast.error('El archivo PDF supera el límite máximo permitido de 25 MB.');
      return;
    }
    onFileSelected?.(file);
  };

  const handleChange = (e) => {
    const file = e.target.files?.[0];
    e.target.value = '';
    validateAndEmit(file);
  };

  const handleDrop = (e) => {
    e.preventDefault();
    setDragging(false);
    if (disabled || uploading) return;
    const file = e.dataTransfer.files?.[0];
    validateAndEmit(file);
  };

  return (
    <div
      className={`dropzone ${dragging ? 'dragging' : ''} ${disabled || uploading ? 'disabled' : ''}`}
      role="button"
      tabIndex={disabled || uploading ? -1 : 0}
      onClick={() => {
        if (!disabled && !uploading) {
          inputRef.current?.click();
        }
      }}
      onKeyDown={(e) => {
        if ((e.key === 'Enter' || e.key === ' ') && !disabled && !uploading) {
          e.preventDefault();
          inputRef.current?.click();
        }
      }}
      onDragOver={(e) => {
        e.preventDefault();
        if (!disabled && !uploading) setDragging(true);
      }}
      onDragLeave={() => setDragging(false)}
      onDrop={handleDrop}
    >
      <input
        ref={inputRef}
        type="file"
        accept="application/pdf,.pdf"
        style={{ display: 'none' }}
        onChange={handleChange}
        disabled={disabled || uploading}
      />
      <div className="dropzone-content">
        <div className="dropzone-icon">
          {uploading ? <span className="spinner spinner-sm" /> : <IconUpload />}
        </div>
        <div style={{ textAlign: 'left' }}>
          <div>
            <strong>{uploading ? 'Subiendo PDF...' : label}</strong>
          </div>
          <div style={{ fontSize: 11.5, color: 'var(--text-muted)' }}>{hint}</div>
        </div>
      </div>
    </div>
  );
}
