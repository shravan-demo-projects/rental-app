import React, { useState } from 'react';
import { useKeenSlider, KeenSliderPlugin, KeenSliderInstance } from 'keen-slider/react';
import 'keen-slider/keen-slider.min.css';

const BannerCarousel: React.FC = () => {
  const [currentSlide, setCurrentSlide] = useState<number>(0);

  const [sliderRef, instanceRef] = useKeenSlider<HTMLDivElement, KeenSliderPlugin>({
    loop: true,
    slideChanged(slider) {
      setCurrentSlide(slider.track.details.rel);
    },
  });
  
  const images: string[] = [
    '/banners/banner1.jpg',
    '/banners/banner2.jpg',
    '/banners/banner3.jpg',
  ];

  return (
    <div className="relative w-full max-w-6xl mx-auto mt-12">
      {/* Carousel */}
      <div ref={sliderRef} className="keen-slider rounded-xl overflow-hidden">
        {images.map((src, idx) => (
          <div key={idx} className="keen-slider__slide flex justify-center items-center">
            <img
              src={src}
              alt={`Banner ${idx + 1}`}
              className="w-full h-52 sm:h-72 md:h-96 object-cover"
            />
          </div>
        ))}
      </div>

      {/* Dots */}
      <div className="flex justify-center mt-4 space-x-2">
        {images.map((_, idx) => (
          <button
            key={idx}
            onClick={() => instanceRef.current?.moveToIdx(idx)}
            className={`h-3 rounded-full transition-all duration-300 ${
              currentSlide === idx ? 'w-6 bg-chair-primary' : 'w-3 bg-gray-400'
            }`}
          ></button>
        ))}
      </div>
    </div>
  );
};

export default BannerCarousel;
