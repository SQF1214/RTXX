import { ChevronLeft } from "lucide-react";
import { Button } from "@/components/ui/button";

export function BackButton({ label, onClick }: { label: string; onClick: () => void }) {
  return (
    <Button type="button" variant="outline" size="sm" onClick={onClick}>
      <ChevronLeft className="mr-2 h-4 w-4" />
      {label}
    </Button>
  );
}

export function EmptyState({ text }: { text: string }) {
  return (
    <div className="flex min-h-48 items-center justify-center rounded-md border border-dashed bg-background text-sm text-muted-foreground">
      {text}
    </div>
  );
}
