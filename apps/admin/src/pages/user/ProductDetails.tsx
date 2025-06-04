import React, { useEffect, useState } from "react";
import { useParams, useNavigate } from "react-router-dom";
import axios from "axios";

interface Product {
  productId: number;
  name: string;
  description: string;
  price: number;
  finalPrice: number;
  images: string;
  productSpecificationDto: {
    [key: string]: string | number | boolean;
  };
}

const formatKey = (key: string) =>
  key
    .replace(/([A-Z])/g, " $1")
    .replace(/^./, (str) => str.toUpperCase());

const ProductDetails = () => {
  const { productId } = useParams<{ productId: string }>();
  const navigate = useNavigate();

  const [product, setProduct] = useState<Product | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    const fetchProduct = async () => {
      try {
        const response = await axios.get<Product>(`http://localhost:8080/products/${productId}`);
        setProduct(response.data);
      } catch (err) {
        setError("Product not found.");
      } finally {
        setLoading(false);
      }
    };

    if (productId) {
      fetchProduct();
    }
  }, [productId]);

  if (loading) return <div className="p-10 text-center">Loading...</div>;
  if (error || !product) return <div className="p-10 text-center">{error}</div>;

  return (
    <main className="max-w-4xl mx-auto px-4 py-10 space-y-10">
      {/* Image + Name + Description + Buttons */}
      <div className="grid grid-cols-1 md:grid-cols-2 gap-8">
        <div className="flex justify-center">
          <img
            src={product.images}
            alt={product.name}
            className="w-full max-w-md rounded-lg shadow-lg"
          />
        </div>

        <div className="flex flex-col justify-between">
          <div>
            <h1 className="text-3xl font-semibold mb-2">{product.name}</h1>
            <p className="text-lg text-gray-700 mb-4">{product.description}</p>
            <p className="text-xl font-bold text-chair-secondary mb-6 space-x-2">
              <span className="line-through opacity-60">${product.price}</span>
              <span className="text-chair-primary font-bold">${product.finalPrice}</span>
            </p>
          </div>

          <div className="flex gap-4">
            <button
              onClick={() => alert("Proceed to Rent")}
              className="rounded-sm px-6 py-3 bg-chair-primary text-white hover:bg-chair-dark"
            >
              Rent Now
            </button>
            <button
              onClick={() => navigate(-1)}
              className="border-chair-secondary text-chair-secondary hover:bg-chair-secondary hover:text-white rounded-sm px-6 py-3 border"
            >
              Back
            </button>
          </div>
        </div>
      </div>
      
      {/* Specifications Section - Clean Grid Layout */}
      <div className="mt-10">
        <h2 className="text-xl font-semibold mb-4">Specifications:</h2>
        <div className="grid grid-cols-1 sm:grid-cols-2 md:grid-cols-3 gap-y-3">
          {product.productSpecificationDto &&
            Object.entries(product.productSpecificationDto).map(([key, value], idx) => (
              <div key={idx} className="flex flex-col">
                <span className="text-sm text-gray-500">{formatKey(key)}</span>
                <span className="text-base text-gray-800 font-medium">{String(value)}</span>
              </div>
            ))}
        </div>
      </div>
    </main>
  );
};

export default ProductDetails;
