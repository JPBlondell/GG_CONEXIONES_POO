import { useEffect, useState } from 'react';
import { expedientesApi } from '../api/endpoints';
import { IconDownload } from './Icons';
import { Modal } from './Modal';

/**
 * Visor PDF integrado en modal usando Blob URL autenticada y limpieza automatica con URL.revokeObjectURL.
 */
export function PdfViewerModal({ open, idDocumento, titulo, nombreArchivo, onClose }) {
  const [blobUrl, setBlobUrl] = useState('');
  const [filename, setFilename] = useState(nombreArchivo || 'documento.pdf');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  useEffect(() => {
    if (!open || !idDocumento) {
      return undefined;
    }

    let cancelled = false;
    let activeUrl = '';

    setLoading(true);
    setError('');
    setBlobUrl('');

    expedientesApi
      .descargarPdfBlob(idDocumento, nombreArchivo || 'documento.pdf')
      .then(({ url, filename: resolvedName }) => {
        if (cancelled) {
          URL.revokeObjectURL(url);
          return;
        }
        activeUrl = url;
        setBlobUrl(url);
        setFilename(resolvedName || nombreArchivo || 'documento.pdf');
      })
      .catch((err) => {
        if (!cancelled) {
          setError(err.message || 'No se pudo cargar el archivo PDF.');
        }
      })
      .finally(() => {
        if (!cancelled) {
          setLoading(false);
        }
      });

    return () => {
      cancelled = true;
      if (activeUrl) {
        URL.revokeObjectURL(activeUrl);
      }
    };
  }, [open, idDocumento, nombreArchivo]);

  const handleDownload = () => {
    if (!blobUrl) return;
    const link = document.createElement('a');
    link.href = blobUrl;
    link.download = filename || 'documento.pdf';
    document.body.appendChild(link);
    link.click();
    link.remove();
  };

  return (
    <Modal
      open={open}
      onClose={onClose}
      title={titulo || 'Vista Previa de Documento PDF'}
      subtitle={filename}
      size="xl"
      bodyClassName="pdf-modal-body"
      footer={
        <>
          <button
            type="button"
            className="btn btn-primary"
            onClick={handleDownload}
            disabled={!blobUrl || loading}
          >
            <IconDownload />
            Descargar PDF
          </button>
          <button type="button" className="btn btn-secondary" onClick={onClose}>
            Cerrar visor
          </button>
        </>
      }
    >
      {loading && (
        <div className="loading-box" style={{ color: '#E2E8F0', height: '100%' }}>
          <span className="spinner" />
          <span>Cargando documento PDF seguro...</span>
        </div>
      )}

      {!loading && error && (
        <div style={{ padding: 28 }}>
          <div className="alert alert-danger">{error}</div>
        </div>
      )}

      {!loading && !error && blobUrl && (
        <iframe
          className="pdf-frame"
          src={blobUrl}
          title={titulo || filename || 'Visor PDF'}
        />
      )}
    </Modal>
  );
}
