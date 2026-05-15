export default function Toast({ notice }) {
  if (!notice) {
    return null;
  }

  return <div className={`toast toast-${notice.type}`}>{notice.message}</div>;
}
