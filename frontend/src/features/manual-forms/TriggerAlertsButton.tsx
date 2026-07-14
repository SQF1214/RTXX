import { useMutation, useQueryClient } from "@tanstack/react-query";
import { BellRing, Loader2 } from "lucide-react";
import { Button } from "@/components/ui/button";
import { evaluateAlarms } from "@/features/simulator/api";

/**
 * Re-evaluates the enabled alarm thresholds of the form's data points (the given
 * input KPIs plus any roll-up / aggregation instances built on them) against
 * their latest value and raises the corresponding warning & critical alarms.
 * Shared by the built-in forms.
 */
export function TriggerAlertsButton({ kpiIds }: { kpiIds?: number[] }) {
  const qc = useQueryClient();
  const mut = useMutation({
    mutationFn: () => evaluateAlarms(kpiIds),
    onSuccess: () => {
      qc.invalidateQueries({ queryKey: ["close-loop-alarms"] });
    },
  });

  const result = mut.data;

  return (
    <div className="flex items-center gap-2">
      {result ? (
        <span className="text-xs text-muted-foreground">
          {result.triggered} active ({result.critical} red / {result.warning} yellow) of{" "}
          {result.evaluated} checked
        </span>
      ) : null}
      {mut.isError ? (
        <span className="text-xs text-destructive">{(mut.error as Error).message}</span>
      ) : null}
      <Button
        size="sm"
        variant="outline"
        disabled={mut.isPending}
        onClick={() => mut.mutate()}
      >
        {mut.isPending ? (
          <Loader2 className="mr-1 h-4 w-4 animate-spin" />
        ) : (
          <BellRing className="mr-1 h-4 w-4" />
        )}
        Trigger Alerts
      </Button>
    </div>
  );
}
