import './Button.css';

function Button({
  children,
  variant = 'secondary',
  size = 'md',
  type = 'button',
  disabled = false,
  loading = false,
  className = '',
  ...props
}) {
  return (
    <button
      type={type}
      disabled={disabled || loading}
      className={`btn btn--${variant} btn--${size} ${loading ? 'btn--loading' : ''} ${className}`.trim()}
      {...props}
    >
      {children}
    </button>
  );
}

export default Button;
