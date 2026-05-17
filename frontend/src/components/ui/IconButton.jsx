export default function IconButton({ icon: Icon, label, onClick, variant = "primary", size = "md", className = "" }) {
  const sizeMap = { sm: 14, md: 16, lg: 18 };
  return (
    <button
      type="button"
      className={`btn btn-${variant} inline icon-btn ${className}`}
      onClick={onClick}
      title={label}
    >
      {Icon ? <Icon size={sizeMap[size] || 16} strokeWidth={2} /> : null}
      {label ? <span>{label}</span> : null}
    </button>
  );
}
