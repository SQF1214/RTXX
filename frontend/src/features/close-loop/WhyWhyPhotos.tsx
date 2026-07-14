import { useEffect, useRef, useState } from "react";
import { useMutation } from "@tanstack/react-query";
import { ChevronLeft, ChevronRight, ImagePlus, Loader2, Trash2, X } from "lucide-react";
import { apiFetchBlobUrl } from "@/lib/api";
import { Photo, PhotoUploadBody } from "@/features/close-loop/whyWhyReportApi";

function fileToBase64(file: File): Promise<{ data: string; contentType: string }> {
  return new Promise((resolve, reject) => {
    const reader = new FileReader();
    reader.onload = () => {
      const result = String(reader.result || "");
      const comma = result.indexOf(",");
      resolve({ data: comma >= 0 ? result.slice(comma + 1) : result, contentType: file.type || "image/png" });
    };
    reader.onerror = () => reject(reader.error);
    reader.readAsDataURL(file);
  });
}

/**
 * A compact photo control: an upload button + a thumbnail count badge that opens
 * a lightbox with prev/next/delete. Works for report / why-node / task photos.
 */
export function PhotoGallery({
  photos,
  disabled,
  compact,
  onUpload,
  onDelete,
  onChanged,
  canDelete = true,
}: {
  photos: Photo[];
  disabled?: boolean;
  compact?: boolean;
  onUpload: (body: PhotoUploadBody) => Promise<Photo>;
  onDelete: (photoId: number) => Promise<unknown>;
  onChanged: () => void;
  canDelete?: boolean;
}) {
  const inputRef = useRef<HTMLInputElement>(null);
  const [lightboxIndex, setLightboxIndex] = useState<number | null>(null);

  const uploadMut = useMutation({
    mutationFn: async (file: File) => {
      const { data, contentType } = await fileToBase64(file);
      return onUpload({ filename: file.name, content_type: contentType, data_base64: data });
    },
    onSuccess: () => onChanged(),
  });

  const handleFiles = (files: FileList | null) => {
    if (!files) return;
    Array.from(files).forEach((f) => uploadMut.mutate(f));
    if (inputRef.current) inputRef.current.value = "";
  };

  return (
    <div className="flex items-center gap-2">
      {!disabled ? (
        <>
          <input ref={inputRef} type="file" accept="image/*" multiple className="hidden" onChange={(e) => handleFiles(e.target.files)} />
          <button
            type="button"
            onClick={() => inputRef.current?.click()}
            disabled={uploadMut.isPending}
            className={
              "inline-flex items-center gap-1 rounded-md border border-input px-2 text-xs text-slate-600 hover:bg-slate-50 " +
              (compact ? "h-7" : "h-8")
            }
          >
            {uploadMut.isPending ? <Loader2 className="h-3.5 w-3.5 animate-spin" /> : <ImagePlus className="h-3.5 w-3.5" />}
            {compact ? "" : "Photo"}
          </button>
        </>
      ) : null}
      {photos.length ? (
        <button
          type="button"
          onClick={() => setLightboxIndex(0)}
          className="inline-flex items-center gap-1 rounded-md bg-violet-50 px-2 py-1 text-xs font-medium text-violet-700 hover:bg-violet-100"
          title="View photos"
        >
          <ImagePlus className="h-3.5 w-3.5" /> {photos.length}
        </button>
      ) : null}
      {uploadMut.isError ? <span className="text-xs text-destructive">{(uploadMut.error as Error).message}</span> : null}

      {lightboxIndex != null && photos[lightboxIndex] ? (
        <Lightbox
          photos={photos}
          index={lightboxIndex}
          setIndex={setLightboxIndex}
          canDelete={canDelete && !disabled}
          onDelete={async (id) => {
            await onDelete(id);
            onChanged();
          }}
        />
      ) : null}
    </div>
  );
}

function Lightbox({
  photos,
  index,
  setIndex,
  canDelete,
  onDelete,
}: {
  photos: Photo[];
  index: number;
  setIndex: (i: number | null) => void;
  canDelete: boolean;
  onDelete: (id: number) => Promise<void>;
}) {
  const [url, setUrl] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);
  const [confirmDel, setConfirmDel] = useState(false);
  const photo = photos[index];

  useEffect(() => {
    let revoked: string | null = null;
    let active = true;
    setLoading(true);
    setUrl(null);
    apiFetchBlobUrl(photo.url)
      .then((u) => {
        if (active) {
          revoked = u;
          setUrl(u);
        } else {
          URL.revokeObjectURL(u);
        }
      })
      .catch(() => {})
      .finally(() => active && setLoading(false));
    return () => {
      active = false;
      if (revoked) URL.revokeObjectURL(revoked);
    };
  }, [photo.url]);

  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      if (e.key === "Escape") setIndex(null);
      if (e.key === "ArrowLeft" && index > 0) setIndex(index - 1);
      if (e.key === "ArrowRight" && index < photos.length - 1) setIndex(index + 1);
    };
    document.addEventListener("keydown", onKey);
    return () => document.removeEventListener("keydown", onKey);
  }, [index, photos.length, setIndex]);

  return (
    <div className="fixed inset-0 z-[80] flex items-center justify-center bg-black/80 p-6">
      <div className="absolute right-4 top-4 flex items-center gap-2">
        {canDelete ? (
          confirmDel ? (
            <div className="flex items-center gap-1 rounded-md bg-white px-2 py-1 text-xs">
              <span className="text-slate-700">Delete?</span>
              <button
                type="button"
                className="rounded bg-red-600 px-2 py-0.5 text-white"
                onClick={async () => {
                  await onDelete(photo.id);
                  const remaining = photos.length - 1;
                  if (remaining <= 0) setIndex(null);
                  else setIndex(Math.min(index, remaining - 1));
                  setConfirmDel(false);
                }}
              >
                Yes
              </button>
              <button type="button" className="rounded px-2 py-0.5 text-slate-600" onClick={() => setConfirmDel(false)}>
                No
              </button>
            </div>
          ) : (
            <button type="button" onClick={() => setConfirmDel(true)} className="rounded-full bg-white/90 p-2 text-red-600 hover:bg-white">
              <Trash2 className="h-5 w-5" />
            </button>
          )
        ) : null}
        <button type="button" onClick={() => setIndex(null)} className="rounded-full bg-white/90 p-2 text-slate-700 hover:bg-white">
          <X className="h-5 w-5" />
        </button>
      </div>

      {index > 0 ? (
        <button type="button" onClick={() => setIndex(index - 1)} className="absolute left-4 rounded-full bg-white/80 p-2 text-slate-700 hover:bg-white">
          <ChevronLeft className="h-6 w-6" />
        </button>
      ) : null}
      {index < photos.length - 1 ? (
        <button type="button" onClick={() => setIndex(index + 1)} className="absolute right-4 bottom-1/2 rounded-full bg-white/80 p-2 text-slate-700 hover:bg-white">
          <ChevronRight className="h-6 w-6" />
        </button>
      ) : null}

      <div className="flex max-h-full max-w-full flex-col items-center gap-2">
        {loading ? (
          <Loader2 className="h-8 w-8 animate-spin text-white" />
        ) : url ? (
          <img src={url} alt={photo.filename} className="max-h-[80vh] max-w-[86vw] rounded object-contain" />
        ) : (
          <span className="text-white">Failed to load image</span>
        )}
        <span className="text-xs text-white/80">
          {photo.filename} ({index + 1}/{photos.length})
        </span>
      </div>
    </div>
  );
}
