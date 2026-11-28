import { useEffect, useRef } from 'react';
import './WorkshopInfo.css';

export function WorkshopInfo({ isOpen, onOpen, onClose }: {
  isOpen: boolean; onOpen: () => void; onClose: () => void;
}) {
  const dialog = useRef<HTMLDialogElement>(null);
  useEffect(() => {
    if (isOpen) dialog.current?.showModal();
    else dialog.current?.close();
  }, [isOpen]);
  return <>
    <button className="workshop-about" aria-label="About Solar System 3D" onClick={onOpen}>i</button>
    <dialog ref={dialog} className="workshop-dialog" onCancel={onClose} onClose={onClose}>
      <button className="workshop-close" aria-label="Close information" onClick={onClose}>×</button>
      <p className="workshop-eyebrow">WORKSHOP EDITION</p>
      <h2>Solar System 3D</h2>
      <p>Explore all eight planets, follow their moons, and change the pace of the solar system. Drag to orbit and pinch to zoom.</p>
      <p>Sizes, distances and motion are scaled for this educational visualization. Speed values are animation controls.</p>
      <h3>Designed by Parasmani Kushwaha</h3>
      <p>An Android workshop experience with camera AR and a companion Webots simulation. On a supported phone, choose Place in AR, scan a table or floor, and tap to place the solar system.</p>
      <a href="https://github.com/parasmani-dev/Advancced-XR-Workshop">Project on GitHub</a>
      <button className="workshop-done" onClick={onClose}>Continue exploring</button>
    </dialog>
  </>;
}
