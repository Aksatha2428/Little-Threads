import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { extractApiError } from '../api/apiClient';
import { createRfq, resolveDesignUrl, uploadRfqDesign } from '../api/rfqApi';
import ErrorAlert from '../components/ErrorAlert';

export default function RfqCreatePage() {
  const navigate = useNavigate();
  const [form, setForm] = useState({
    title: '',
    garmentType: '',
    fabric: '',
    colors: '',
    sizeBreakdown: '',
    quantity: '100',
    targetUnitPrice: '',
    logoUrl: '',
    designFileUrl: '',
    customerNotes: '',
  });

  const [uploading, setUploading] = useState(false);
  const [uploadedInfo, setUploadedInfo] = useState(null);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState(null);

  const handleField = (name, value) => {
    setForm((prev) => ({ ...prev, [name]: value }));
  };

  const handleFileUpload = async (e) => {
    const file = e.target.files?.[0];
    if (!file) return;
    setUploading(true);
    setError(null);
    try {
      const uploaded = await uploadRfqDesign(file);
      setUploadedInfo(uploaded);
      handleField('designFileUrl', uploaded.fileUrl);
    } catch (err) {
      setError(extractApiError(err));
    } finally {
      setUploading(false);
    }
  };

  const handleSubmit = async (e) => {
    e.preventDefault();
    setSubmitting(true);
    setError(null);
    try {
      const payload = {
        title: form.title.trim(),
        garmentType: form.garmentType.trim(),
        fabric: form.fabric.trim(),
        colors: form.colors.trim(),
        sizeBreakdown: form.sizeBreakdown.trim(),
        quantity: Number(form.quantity),
        targetUnitPrice: form.targetUnitPrice ? Number(form.targetUnitPrice) : undefined,
        logoUrl: form.logoUrl.trim() || undefined,
        designFileUrl: form.designFileUrl.trim() || undefined,
        customerNotes: form.customerNotes.trim() || undefined,
      };
      const created = await createRfq(payload);
      navigate(`/rfqs/${created.rfqId}`);
    } catch (err) {
      setError(extractApiError(err));
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div>
      <div className="page-header">
        <div>
          <h1 className="page-title">Submit Custom Garment RFQ</h1>
          <p className="page-subtitle">
            Upload artwork/tech-pack and specify garment fabric, colors, and size breakdown.
          </p>
        </div>
        <Link to="/rfqs" className="btn btn-secondary btn-sm">
          ← Back to RFQs
        </Link>
      </div>

      <ErrorAlert error={error} onDismiss={() => setError(null)} />

      <form className="card" onSubmit={handleSubmit}>
        <div className="form-grid">
          <div className="form-group">
            <label htmlFor="rfq-title">RFQ Title *</label>
            <input
              id="rfq-title"
              type="text"
              required
              maxLength={150}
              className="form-control"
              value={form.title}
              onChange={(e) => handleField('title', e.target.value)}
              placeholder="e.g. Annual Day Embroidered Polos"
            />
          </div>

          <div className="form-group">
            <label htmlFor="rfq-garment">Garment Type *</label>
            <input
              id="rfq-garment"
              type="text"
              required
              maxLength={100}
              className="form-control"
              value={form.garmentType}
              onChange={(e) => handleField('garmentType', e.target.value)}
              placeholder="e.g. Polo T-Shirt"
            />
          </div>

          <div className="form-group">
            <label htmlFor="rfq-fabric">Fabric *</label>
            <input
              id="rfq-fabric"
              type="text"
              required
              maxLength={100}
              className="form-control"
              value={form.fabric}
              onChange={(e) => handleField('fabric', e.target.value)}
              placeholder="e.g. 220 GSM Combed Cotton Pique"
            />
          </div>

          <div className="form-group">
            <label htmlFor="rfq-colors">Colors *</label>
            <input
              id="rfq-colors"
              type="text"
              required
              maxLength={200}
              className="form-control"
              value={form.colors}
              onChange={(e) => handleField('colors', e.target.value)}
              placeholder="e.g. Royal Blue, White Collar"
            />
          </div>

          <div className="form-group">
            <label htmlFor="rfq-qty">Total Quantity *</label>
            <input
              id="rfq-qty"
              type="number"
              required
              min="1"
              className="form-control"
              value={form.quantity}
              onChange={(e) => handleField('quantity', e.target.value)}
            />
          </div>

          <div className="form-group">
            <label htmlFor="rfq-target">Target Unit Price (INR)</label>
            <input
              id="rfq-target"
              type="number"
              step="0.01"
              min="0.01"
              className="form-control"
              value={form.targetUnitPrice}
              onChange={(e) => handleField('targetUnitPrice', e.target.value)}
              placeholder="Optional target price per piece"
            />
          </div>

          <div className="form-group full">
            <label htmlFor="rfq-sizes">Size Breakdown *</label>
            <input
              id="rfq-sizes"
              type="text"
              required
              maxLength={1000}
              className="form-control"
              value={form.sizeBreakdown}
              onChange={(e) => handleField('sizeBreakdown', e.target.value)}
              placeholder="e.g. 4-5Y:50, 6-7Y:100, 8-9Y:50"
            />
          </div>

          <div className="form-group">
            <label htmlFor="rfq-upload">Upload Design / Crest File (.png, .jpg, .webp, .pdf, .svg)</label>
            <input
              id="rfq-upload"
              type="file"
              accept=".png,.jpg,.jpeg,.webp,.pdf,.svg"
              className="form-control"
              onChange={handleFileUpload}
              disabled={uploading}
            />
            {uploading && <span className="muted">Uploading design file...</span>}
            {uploadedInfo && (
              <span className="muted">
                Uploaded{' '}
                <a href={resolveDesignUrl(uploadedInfo.fileUrl)} target="_blank" rel="noreferrer">
                  {uploadedInfo.fileName}
                </a>{' '}
                ({uploadedInfo.sizeBytes} bytes)
              </span>
            )}
          </div>

          <div className="form-group">
            <label htmlFor="rfq-design-url">Design File URL (auto-filled on upload)</label>
            <input
              id="rfq-design-url"
              type="text"
              maxLength={500}
              className="form-control"
              value={form.designFileUrl}
              onChange={(e) => handleField('designFileUrl', e.target.value)}
              placeholder="/api/rfq/designs/..."
            />
          </div>

          <div className="form-group full">
            <label htmlFor="rfq-logo-url">External Logo URL</label>
            <input
              id="rfq-logo-url"
              type="text"
              maxLength={500}
              className="form-control"
              value={form.logoUrl}
              onChange={(e) => handleField('logoUrl', e.target.value)}
              placeholder="Optional external logo link"
            />
          </div>

          <div className="form-group full">
            <label htmlFor="rfq-notes">Customer Notes</label>
            <textarea
              id="rfq-notes"
              rows={3}
              maxLength={1000}
              className="form-control"
              value={form.customerNotes}
              onChange={(e) => handleField('customerNotes', e.target.value)}
              placeholder="Embroidery placement, packaging, or delivery timeline requirements"
            />
          </div>
        </div>

        <button type="submit" className="btn btn-primary" disabled={submitting || uploading}>
          {submitting ? 'Submitting RFQ...' : 'Submit RFQ'}
        </button>
      </form>
    </div>
  );
}
