import { useState } from "react";

export function Tabs({ children, defaultIndex = 0 }) {
  const [active, setActive] = useState(defaultIndex);
  return (
    <div className="tabs">
      <div className="tabs-list">
        {children.map((child, index) =>
          child ? (
            <button
              key={index}
              type="button"
              className={`tab-trigger ${active === index ? "active" : ""}`}
              onClick={() => setActive(index)}
            >
              {child.props.label}
            </button>
          ) : null
        )}
      </div>
      <div className="tabs-content">
        {children.map((child, index) =>
          child ? (
            <div key={index} className={`tab-panel ${active === index ? "active" : ""}`}>
              {child.props.children}
            </div>
          ) : null
        )}
      </div>
    </div>
  );
}

export function Tab({ label, children }) {
  return <div label={label}>{children}</div>;
}
