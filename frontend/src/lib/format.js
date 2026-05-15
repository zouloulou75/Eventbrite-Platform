export function formatDateTime(value) {
  if (!value) {
    return "Non défini";
  }

  return new Intl.DateTimeFormat("fr-TN", {
    dateStyle: "medium",
    timeStyle: "short"
  }).format(new Date(value));
}

export function formatMoney(value, currency = "TND") {
  const amount = Number(value ?? 0);
  return new Intl.NumberFormat("fr-TN", {
    style: "currency",
    currency,
    minimumFractionDigits: 2
  }).format(amount);
}

export function toDateTimeLocalValue(value) {
  if (!value) {
    return "";
  }

  const date = new Date(value);
  const tzOffset = date.getTimezoneOffset() * 60000;
  return new Date(date.getTime() - tzOffset).toISOString().slice(0, 16);
}

export function toApiDateTime(value) {
  return value ? new Date(value).toISOString() : null;
}

export function normalizePage(payload) {
  if (!payload?.data) {
    return [];
  }

  if (Array.isArray(payload.data)) {
    return payload.data;
  }

  if (Array.isArray(payload.data.content)) {
    return payload.data.content;
  }

  return [];
}

export function emptyToNull(value) {
  if (value === null || value === undefined) {
    return null;
  }

  const trimmed = typeof value === "string" ? value.trim() : value;
  return trimmed === "" ? null : trimmed;
}

export function numberOrNull(value) {
  if (value === "" || value === null || value === undefined) {
    return null;
  }

  return Number(value);
}

export function booleanOrNull(value) {
  if (value === "" || value === null || value === undefined) {
    return null;
  }

  if (typeof value === "boolean") {
    return value;
  }

  return value === "true";
}
