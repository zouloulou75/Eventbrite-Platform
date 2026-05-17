import { apiRequest } from "./api";

export const api = {
  auth: {
    login: (body) => apiRequest("/api/auth/login", { method: "POST", body }),
    register: (body) => apiRequest("/api/auth/register", { method: "POST", body })
  },
  events: {
    list: (page = 0, size = 24) => apiRequest(`/api/events?page=${page}&size=${size}`),
    my: (auth) => apiRequest("/api/events/my", {}, auth),
    upcoming: (page = 0, size = 24) => apiRequest(`/api/events/upcoming?page=${page}&size=${size}`),
    detail: (id) => apiRequest(`/api/events/${id}`),
    filter: (body, page = 0, size = 24) =>
      apiRequest(`/api/events/filter?page=${page}&size=${size}`, { method: "POST", body }),
    create: (body, auth) => apiRequest("/api/events", { method: "POST", body }, auth),
    update: (id, body, auth) => apiRequest(`/api/events/${id}`, { method: "PUT", body }, auth),
    remove: (id, auth) => apiRequest(`/api/events/${id}`, { method: "DELETE" }, auth)
  },
  bookings: {
    my: (page = 0, size = 20, auth) => apiRequest(`/api/bookings/my-bookings?page=${page}&size=${size}`, {}, auth),
    create: (body, auth) => apiRequest("/api/bookings", { method: "POST", body }, auth),
    confirmPayment: (id, auth) => apiRequest(`/api/bookings/${id}/confirm-payment`, { method: "POST" }, auth),
    cancel: (id, reason, auth) =>
      apiRequest(`/api/bookings/${id}/cancel?reason=${encodeURIComponent(reason)}`, { method: "POST" }, auth),
    byReference: (reference, auth) => apiRequest(`/api/bookings/reference/${reference}`, {}, auth),
    verifyQr: (qrCode, auth) => apiRequest(`/api/bookings/verify-qr?qrCode=${encodeURIComponent(qrCode)}`, {}, auth),
    checkIn: (qrCode, auth) => apiRequest(`/api/bookings/check-in?qrCode=${encodeURIComponent(qrCode)}`, { method: "POST" }, auth),
    byEvent: (eventId, auth) => apiRequest(`/api/bookings/event/${eventId}`, {}, auth),
    stats: (eventId, auth) => apiRequest(`/api/bookings/event/${eventId}/stats`, {}, auth)
  },
  tickets: {
    detail: (id) => apiRequest(`/api/tickets/${id}`),
    deactivate: (id, auth) => apiRequest(`/api/tickets/${id}/deactivate`, { method: "PATCH" }, auth)
  },
  payments: {
    byId: (id, auth) => apiRequest(`/api/payments/${id}`, {}, auth),
    byTransaction: (transactionId, auth) => apiRequest(`/api/payments/transaction/${transactionId}`, {}, auth)
  },
  users: {
    list: (auth) => apiRequest("/api/users", {}, auth),
    getById: (id, auth) => apiRequest(`/api/users/${id}`, {}, auth),
    remove: (id, auth) => apiRequest(`/api/users/${id}`, { method: "DELETE" }, auth)
  }
};
