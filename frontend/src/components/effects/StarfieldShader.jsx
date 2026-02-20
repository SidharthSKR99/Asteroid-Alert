import { useRef, useMemo } from 'react'
import { useFrame } from '@react-three/fiber'
import * as THREE from 'three'

const StarfieldMaterial = new THREE.ShaderMaterial({
    uniforms: {
        time: { value: 0 },
        warpSpeed: { value: 0 },
        color: { value: new THREE.Color('#a0d8ef') }
    },
    vertexShader: `
    uniform float time;
    uniform float warpSpeed;
    attribute float size;
    attribute float randomOffset;
    varying float vAlpha;

    void main() {
      vec3 pos = position;
      
      // Infinite tunnel effect
      // Move Z based on time and speed
      float z = pos.z + time * (5.0 + warpSpeed * 20.0);
      
      // Wrap around (modulo)
      // Assuming initial Z range is -100 to 100
      z = mod(z, 200.0) - 100.0;
      
      // Warp stretch effect
      // When warping, stretch z? Or just move faster.
      // Let's stick to moving faster for now, stretch requires geometry distortion (lines).
      
      vec4 mvPosition = modelViewMatrix * vec4(pos.x, pos.y, z, 1.0);
      
      gl_Position = projectionMatrix * mvPosition;
      
      // Size attenuation
      gl_PointSize = size * (300.0 / -mvPosition.z);
      
      // Fade out at ends
      float distance = abs(z);
      vAlpha = 1.0 - smoothstep(80.0, 100.0, distance);
    }
  `,
    fragmentShader: `
    uniform vec3 color;
    varying float vAlpha;
    
    void main() {
      // Soft circular particle
      vec2 center = gl_PointCoord - 0.5;
      float dist = length(center);
      float alpha = 1.0 - smoothstep(0.4, 0.5, dist);
      
      gl_FragColor = vec4(color, alpha * vAlpha);
    }
  `,
    transparent: true,
    depthWrite: false,
    blending: THREE.AdditiveBlending
})

export default function StarfieldShader({ count = 8000, speed = 0.5, active = false }) {
    const mesh = useRef()

    // Generate particles
    const particles = useMemo(() => {
        const positions = new Float32Array(count * 3)
        const sizes = new Float32Array(count)
        const randomOffsets = new Float32Array(count)

        for (let i = 0; i < count; i++) {
            // Random spread
            positions[i * 3] = (Math.random() - 0.5) * 200 // x
            positions[i * 3 + 1] = (Math.random() - 0.5) * 200 // y
            positions[i * 3 + 2] = (Math.random() - 0.5) * 200 // z initial

            sizes[i] = Math.random() * 2.0
            randomOffsets[i] = Math.random() * 100.0
        }
        return { positions, sizes, randomOffsets }
    }, [count])

    // Clone material to avoid sharing uniforms across instances if multiple exist
    const material = useMemo(() => StarfieldMaterial.clone(), [])

    useFrame((state, delta) => {
        if (material) {
            // Smoothly ramp speed
            const targetSpeed = active ? 2.0 : 0.0;
            // material.uniforms.warpSpeed.value = THREE.MathUtils.lerp(material.uniforms.warpSpeed.value, targetSpeed, 0.05)

            // Accumulate time manually to avoid jitter from large state.clock.elapsedTime if needed, 
            // but state.clock is usually fine.
            // Actually, updating time uniform:
            material.uniforms.time.value += delta * (0.5 + material.uniforms.warpSpeed.value);

            // Lerp warp value
            material.uniforms.warpSpeed.value += (targetSpeed - material.uniforms.warpSpeed.value) * 0.1
        }
    })

    return (
        <points ref={mesh} material={material}>
            <bufferGeometry>
                <bufferAttribute attach="attributes-position" count={count} array={particles.positions} itemSize={3} />
                <bufferAttribute attach="attributes-size" count={count} array={particles.sizes} itemSize={1} />
                <bufferAttribute attach="attributes-randomOffset" count={count} array={particles.randomOffsets} itemSize={1} />
            </bufferGeometry>
        </points>
    )
}
