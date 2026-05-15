import { Link } from "react-router-dom";
import Panel from "../components/ui/Panel";

export default function NotFoundPage() {
  return (
    <Panel title="Route introuvable" subtitle="La page demandée n’existe pas dans l’interface React.">
      <p>Retourne vers la découverte publique ou vers ton dashboard.</p>
      <div className="row wrap">
        <Link className="btn btn-primary inline" to="/">Accueil</Link>
        <Link className="btn btn-secondary inline" to="/dashboard">Dashboard</Link>
      </div>
    </Panel>
  );
}
