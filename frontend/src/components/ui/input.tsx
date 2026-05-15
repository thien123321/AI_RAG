import { forwardRef, InputHTMLAttributes } from "react";
import { cn } from "../../lib/utils";

export const Input = forwardRef<HTMLInputElement, InputHTMLAttributes<HTMLInputElement>>(function Input(props, ref) {
  return (
    <input
      ref={ref}
      {...props}
      className={cn(
        "w-full rounded-xl border border-black/10 bg-white/80 px-3 py-2 text-sm outline-none ring-0 transition focus:border-ink",
        props.className
      )}
    />
  );
});
