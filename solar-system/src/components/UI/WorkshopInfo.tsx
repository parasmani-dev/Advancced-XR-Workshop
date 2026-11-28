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
    <button className="workshop-about" aria-label="About and credits" onClick={onOpen}>i</button>
    <dialog ref={dialog} className="workshop-dialog" onCancel={onClose} onClose={onClose}>
      <button className="workshop-close" aria-label="Close credits" onClick={onClose}>×</button>
      <p className="workshop-eyebrow">WORKSHOP EDITION</p>
      <h2>Solar System 3D</h2>
      <p>Explore all eight planets, follow their moons, and change the pace of the solar system. Drag to orbit and pinch to zoom.</p>
      <p>Sizes, distances and motion are scaled for this educational visualization. Speed values are animation controls.</p>
      <h3>Designed by Parasmani Kushwaha</h3>
      <p>An offline Android workshop experience with a companion Webots simulation.</p>
      <a href="https://github.com/parasmani-dev/Advancced-XR-Workshop">Project on GitHub</a>
      <details className="workshop-licenses">
        <summary>Open-source licenses and acknowledgements</summary>
        <p>This workshop edition adapts Solar System 3D by Sanghel González under the MIT license. The original copyright and permission notice are included with the software.</p>
        <a href="https://github.com/Sanghel/solar-system-3d">Upstream source</a>
        <p>Planet maps and Moon imagery: Solar System Scope / INOVE, CC BY 4.0. Satellite imagery: NASA / USGS. Nebula images are retained from the upstream project.</p>
        <a href="https://www.solarsystemscope.com/textures/">Texture license and attribution</a>
        <p>Built with React, Three.js, React Three Fiber and Drei.</p>
        <a href="/THIRD_PARTY_NOTICES.txt">Read complete bundled notices</a>
      </details>
      <button className="workshop-done" onClick={onClose}>Continue exploring</button>
    </dialog>
  </>;
}
