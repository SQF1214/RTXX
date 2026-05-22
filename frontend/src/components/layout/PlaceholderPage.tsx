export function PlaceholderPage({ title }: { title: string }) {
  return (
    <div className="flex h-full flex-col items-center justify-center text-center">
      <h2 className="text-xl font-semibold text-muted-foreground">{title}</h2>
      <p className="mt-2 text-sm text-muted-foreground">该模块尚未实现。</p>
    </div>
  );
}
