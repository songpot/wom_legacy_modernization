"use client";

import { Button } from "antd";

interface LotNavigatorProps {
  lot: number;
  lotCount: number;
  lotRowCount: number;
  total: number;
  firstIndex: number;
  lastIndex: number;
  onPrevious: () => void;
  onNext: () => void;
}

/**
 * Lot navigation over the filtered result set.
 * The legacy lot size is not documented; see OQ-03 in open-questions.md.
 */
export function LotNavigator({
  lot,
  lotCount,
  lotRowCount,
  total,
  firstIndex,
  lastIndex,
  onPrevious,
  onNext,
}: LotNavigatorProps) {
  return (
    <div className="wom-lot-navigator">
      <Button
        data-testid="previous-lot-button"
        disabled={lot <= 1}
        onClick={onPrevious}
        size="small"
      >
        Previous Lot
      </Button>
      <Button
        data-testid="next-lot-button"
        disabled={lot >= lotCount}
        onClick={onNext}
        size="small"
      >
        Next Lot
      </Button>
      <span className="wom-lot-navigator__summary" data-testid="lot-summary">
        Lot <strong>{lot}</strong> of <strong>{lotCount}</strong>
        {" · "}
        records <strong>{firstIndex}</strong>–<strong>{lastIndex}</strong> ·{" "}
        <strong>{lotRowCount}</strong> in this lot ·{" "}
        <strong data-testid="total-records">{total}</strong> matching
      </span>
    </div>
  );
}
