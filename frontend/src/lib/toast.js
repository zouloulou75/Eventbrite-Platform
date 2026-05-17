const listeners = new Set();

export function toast(message, type = "error") {
  const id = Date.now() + Math.random();
  listeners.forEach((fn) => fn({ id, message, type }));
}

export function toastSuccess(message) {
  toast(message, "success");
}

export function toastError(message) {
  toast(message, "error");
}

export function subscribeToasts(fn) {
  listeners.add(fn);
  return () => listeners.delete(fn);
}
