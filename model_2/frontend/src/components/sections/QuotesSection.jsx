import { useRef } from 'react'
import { motion, useScroll, useTransform, useInView } from 'framer-motion'

const quotes = [
    {
        text: "The universe is under no obligation to make sense to you.",
        author: "Neil deGrasse Tyson",
        index: "001"
    },
    {
        text: "For small creatures such as we, the vastness is bearable only through love.",
        author: "Carl Sagan",
        index: "002"
    },
    {
        text: "We are a way for the universe to know itself.",
        author: "Carl Sagan",
        index: "003"
    }
]

function Quote({ quote, index }) {
    const ref = useRef(null)
    const isInView = useInView(ref, { once: false, margin: "-40%" })

    const { scrollYProgress } = useScroll({
        target: ref,
        offset: ["start end", "end start"]
    })

    const y = useTransform(scrollYProgress, [0, 1], [100, -100])
    const opacity = useTransform(scrollYProgress, [0, 0.3, 0.7, 1], [0, 1, 1, 0])

    return (
        <motion.div
            ref={ref}
            style={{ opacity }}
            className="min-h-screen flex items-center justify-center px-8 md:px-16"
        >
            <div className="max-w-5xl">
                {/* Quote Index */}
                <motion.p
                    initial={{ opacity: 0, x: -20 }}
                    animate={isInView ? { opacity: 0.3, x: 0 } : {}}
                    transition={{ duration: 0.6 }}
                    className="text-caption mb-8"
                >
                    / {quote.index}
                </motion.p>

                {/* Quote Text */}
                <motion.blockquote
                    style={{ y }}
                    className="text-3xl md:text-5xl lg:text-6xl font-light leading-tight mb-12"
                >
                    {quote.text.split(' ').map((word, i, arr) => (
                        <motion.span
                            key={i}
                            initial={{ opacity: 0, y: 20 }}
                            animate={isInView ? { opacity: 1, y: 0 } : {}}
                            transition={{ duration: 0.5, delay: i * 0.03 }}
                            className="inline"
                        >
                            {word}{i < arr.length - 1 ? ' ' : ''}
                        </motion.span>
                    ))}
                </motion.blockquote>

                {/* Author */}
                <motion.div
                    initial={{ opacity: 0, y: 20 }}
                    animate={isInView ? { opacity: 1, y: 0 } : {}}
                    transition={{ duration: 0.6, delay: 0.5 }}
                    className="flex items-center gap-8"
                >
                    <div className="w-16 h-[1px] bg-white/20" />
                    <p className="text-caption">{quote.author}</p>
                </motion.div>
            </div>
        </motion.div>
    )
}

export default function QuotesSection() {
    const containerRef = useRef(null)

    return (
        <section ref={containerRef} className="relative text-white min-h-screen">
            {/* Section Header */}
            <div className="h-screen flex items-center justify-center">
                <div className="text-center px-8">
                    <motion.p
                        initial={{ opacity: 0 }}
                        whileInView={{ opacity: 1 }}
                        transition={{ duration: 1 }}
                        viewport={{ once: true }}
                        className="text-caption mb-4"
                    >
                        / 002 — INSPIRATION
                    </motion.p>

                    <motion.h2
                        initial={{ opacity: 0, y: 30 }}
                        whileInView={{ opacity: 1, y: 0 }}
                        transition={{ duration: 0.8, delay: 0.2 }}
                        viewport={{ once: true }}
                        className="heading-md"
                    >
                        Words that guide us
                    </motion.h2>
                </div>
            </div>

            {/* Quotes */}
            {quotes.map((quote, index) => (
                <Quote key={index} quote={quote} index={index} />
            ))}

            {/* Decorative line */}
            <motion.div
                className="absolute left-1/2 top-0 bottom-0 w-[1px] -translate-x-1/2"
                style={{
                    background: 'linear-gradient(to bottom, transparent, rgba(255,255,255,0.1) 20%, rgba(255,255,255,0.1) 80%, transparent)'
                }}
            />
        </section>
    )
}
