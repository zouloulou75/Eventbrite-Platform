import { useEffect, useState } from "react";
import BookingCard from "../components/bookings/BookingCard";
import Panel from "../components/ui/Panel";
import EmptyState from "../components/ui/EmptyState";
import ConfirmModal from "../components/ui/ConfirmModal";
import { api } from "../lib/client";
import { formatDateTime, formatMoney, normalizePage } from "../lib/format";
import { useAuth } from "../context/AuthContext";
import { User, Mail, Building2, Ticket, Search, QrCode, CreditCard, ArrowRightLeft } from "lucide-react";

export default function DashboardPage() {
  const { auth, profile } = useAuth();
  const [bookings, setBookings] = useState([]);
  const [lookup, setLookup] = useState({ reference: "", qrCode: "", paymentId: "", transactionId: "" });
  const [bookingResult, setBookingResult] = useState(null);
  const [paymentResult, setPaymentResult] = useState(null);
  const [error, setError] = useState("");
  const [confirmModal, setConfirmModal] = useState(null);

  useEffect(() => {
    void loadBookings();
  }, []);

  async function loadBookings() {
    setError("");
    try {
      const response = await api.bookings.my(0, 20, auth);
      setBookings(normalizePage(response));
    } catch (loadError) {
      setError(loadError.message);
    }
  }

  async function confirmPayment(id) {
    setError("");
    try {
      const response = await api.bookings.confirmPayment(id, auth);
      setBookingResult(response.data);
      await loadBookings();
    } catch (actionError) {
      setError(actionError.message);
    }
  }

  async function cancelBooking(id) {
    setConfirmModal({
      title: "Annuler la réservation ?",
      message: "L’annulation est définitive et la place sera remise en vente.",
      onConfirm: async () => {
        setConfirmModal(null);
        try {
          const response = await api.bookings.cancel(id, "Annulation depuis le dashboard", auth);
          setBookingResult(response.data);
          await loadBookings();
        } catch (actionError) {
          setError(actionError.message);
        }
      }
    });
  }

  async function submitReference(event) {
    event.preventDefault();
    setError("");
    try {
      const response = await api.bookings.byReference(lookup.reference, auth);
      setBookingResult(response.data);
      setPaymentResult(null);
    } catch (actionError) {
      setError(actionError.message);
    }
  }

  async function submitQr(event) {
    event.preventDefault();
    setError("");
    try {
      const response = await api.bookings.verifyQr(lookup.qrCode, auth);
      setBookingResult(response.data);
      setPaymentResult(null);
    } catch (actionError) {
      setError(actionError.message);
    }
  }

  async function submitPaymentId(event) {
    event.preventDefault();
    setError("");
    try {
      const response = await api.payments.byId(lookup.paymentId, auth);
      setPaymentResult(response.data);
      setBookingResult(null);
    } catch (actionError) {
      setError(actionError.message);
    }
  }

  async function submitTransaction(event) {
    event.preventDefault();
    setError("");
    try {
      const response = await api.payments.byTransaction(lookup.transactionId, auth);
      setPaymentResult(response.data);
      setBookingResult(null);
    } catch (actionError) {
      setError(actionError.message);
    }
  }

  return (
    <div className="page-grid dashboard-layout">
      <Panel title="Profil" subtitle="Vue synthétique du compte connecté.">
        <div className="stats-band">
          <article className="stat-card">
            <span>Utilisateur</span>
            <strong>{profile ? `${profile.firstName} ${profile.lastName}` : `${auth.firstName} ${auth.lastName}`}</strong>
          </article>
          <article className="stat-card">
            <span>Email</span>
            <strong>{auth.email}</strong>
          </article>
          <article className="stat-card">
            <span>Organisation</span>
            <strong>{profile?.organizer?.organizationName || "Aucune"}</strong>
          </article>
          <article className="stat-card">
            <span>Réservations</span>
            <strong>{bookings.length}</strong>
          </article>
        </div>
      </Panel>

      <Panel title="Mes réservations" subtitle="Paiement, statut, QR code et annulation." actions={
        <button className="btn btn-secondary inline icon-btn" type="button" onClick={loadBookings}>
          <Ticket size={14} /> Actualiser
        </button>
      }>
        {error ? <p className="error-text">{error}</p> : null}
        <div className="cards-grid compact">
          {bookings.map((booking) => (
            <BookingCard
              booking={booking}
              key={booking.id}
              onCancel={() => void cancelBooking(booking.id)}
              onConfirm={() => void confirmPayment(booking.id)}
            />
          ))}
        </div>
        {!bookings.length ? <EmptyState title="Pas encore de réservation" text="Réserve un ticket depuis la page publique pour alimenter cet espace." /> : null}
      </Panel>

      <Panel title="Outils rapides" subtitle="Recherche par référence, QR ou paiement.">
        <div className="tools-layout">
          <form className="quick-tool" onSubmit={submitReference}>
            <label><Search size={14} style={{ verticalAlign: "middle", marginRight: 4 }} /> Référence réservation</label>
            <input value={lookup.reference} placeholder="REF-XXXXXX" onChange={(e) => setLookup((c) => ({ ...c, reference: e.target.value }))} />
            <button className="btn btn-secondary" type="submit">Ouvrir</button>
          </form>
          <form className="quick-tool" onSubmit={submitQr}>
            <label><QrCode size={14} style={{ verticalAlign: "middle", marginRight: 4 }} /> QR code</label>
            <input value={lookup.qrCode} placeholder="QR-XXXX-XXXX" onChange={(e) => setLookup((c) => ({ ...c, qrCode: e.target.value }))} />
            <button className="btn btn-secondary" type="submit">Vérifier</button>
          </form>
          <form className="quick-tool" onSubmit={submitPaymentId}>
            <label><CreditCard size={14} style={{ verticalAlign: "middle", marginRight: 4 }} /> ID paiement</label>
            <input value={lookup.paymentId} placeholder="123" onChange={(e) => setLookup((c) => ({ ...c, paymentId: e.target.value }))} />
            <button className="btn btn-secondary" type="submit">Charger</button>
          </form>
          <form className="quick-tool" onSubmit={submitTransaction}>
            <label><ArrowRightLeft size={14} style={{ verticalAlign: "middle", marginRight: 4 }} /> Transaction</label>
            <input value={lookup.transactionId} placeholder="TXN-XXXX" onChange={(e) => setLookup((c) => ({ ...c, transactionId: e.target.value }))} />
            <button className="btn btn-secondary" type="submit">Tracer</button>
          </form>
        </div>
      </Panel>

      {bookingResult ? (
        <Panel title="Réservation chargée" subtitle="Détail complet.">
          <div className="detail-list">
            <div><span>Référence</span><strong>{bookingResult.bookingReference}</strong></div>
            <div><span>Événement</span><strong>{bookingResult.event?.title || "N/A"}</strong></div>
            <div><span>Montant</span><strong>{formatMoney(bookingResult.totalPrice)}</strong></div>
            <div><span>QR code</span><strong>{bookingResult.qrCode}</strong></div>
            <div><span>Check-in</span><strong>{bookingResult.isCheckedIn ? "Oui" : "Non"}</strong></div>
          </div>
        </Panel>
      ) : null}

      {paymentResult ? (
        <Panel title="Paiement chargé" subtitle="Lecture du flux de paiement.">
          <div className="detail-list">
            <div><span>ID</span><strong>{paymentResult.id}</strong></div>
            <div><span>Montant</span><strong>{formatMoney(paymentResult.amount, paymentResult.currency)}</strong></div>
            <div><span>Méthode</span><strong>{paymentResult.paymentMethod}</strong></div>
            <div><span>Statut</span><strong>{paymentResult.status}</strong></div>
            <div><span>Transaction</span><strong>{paymentResult.transactionId || "En attente"}</strong></div>
            <div><span>Créé</span><strong>{formatDateTime(paymentResult.createdAt)}</strong></div>
          </div>
        </Panel>
      ) : null}

      <ConfirmModal
        open={!!confirmModal}
        title={confirmModal?.title}
        message={confirmModal?.message}
        danger
        onConfirm={confirmModal?.onConfirm}
        onCancel={() => setConfirmModal(null)}
      />
    </div>
  );
}
