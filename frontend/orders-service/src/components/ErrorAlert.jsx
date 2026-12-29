export default function ErrorAlert({ error, onDismiss, onRetry }) {
  if (!error) return null;
  const message = typeof error === 'string' ? error : error.message || 'An error occurred';

  return (
    <div className="alert alert-error" role="alert">
      <div>
        <strong>Error{error?.status ? ` (${error.status})` : ''}:</strong> {message}
      </div>
      <div style={{ display: 'flex', gap: '0.4rem' }}>
        {onRetry && (
          <button type="button" className="btn btn-secondary btn-sm" onClick={onRetry}>
            Retry
          </button>
        )}
        {onDismiss && (
          <button type="button" className="btn btn-secondary btn-sm" onClick={onDismiss}>
            Dismiss
          </button>
        )}
      </div>
    </div>
  );
}
