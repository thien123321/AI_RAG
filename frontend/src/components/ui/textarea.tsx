import { forwardRef, TextareaHTMLAttributes } from "react";
import { cn } from "../../lib/utils";

export const Textarea = forwardRef<HTMLTextAreaElement, TextareaHTMLAttributes<HTMLTextAreaElement>>(function Textarea(
  props,
  ref
) {
  return (
    <textarea
      ref={ref}
      {...props}
      className={cn(
        "w-full rounded-xl border border-black/10 bg-white/80 px-3 py-2 text-sm outline-none transition focus:border-ink",
        props.className
      )}
    />
  );
});
